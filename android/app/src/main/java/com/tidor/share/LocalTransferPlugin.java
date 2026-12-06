package com.tidor.share;

import android.net.wifi.WifiManager;
import android.content.Context;
import android.os.Environment;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.JSObject;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.Pattern;

@CapacitorPlugin(name = "LocalTransfer")
public class LocalTransferPlugin extends Plugin {

    private ServerSocket server;
    private Thread serverThread;
    private volatile boolean running = false;
    private final int PORT = 8989;

    @PluginMethod
    public void startServer(PluginCall call) {
        if (running) {
            JSObject result = new JSObject();
            result.put("port", PORT);
            result.put("ip", findLocalIp());
            call.resolve(result);
            return;
        }

        try {
            server = new ServerSocket();
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress("0.0.0.0", PORT));
            running = true;

            serverThread = new Thread(() -> {
                while (running) {
                    try {
                        Socket client = server.accept();
                        new Thread(() -> handleClient(client)).start();
                    } catch (IOException e) {
                        if (running) e.printStackTrace();
                    }
                }
            });

            serverThread.start();

            JSObject result = new JSObject();
            result.put("port", PORT);
            result.put("ip", findLocalIp());
            result.put("folder", "Android/data/com.tidor.share/files/Download");
            call.resolve(result);

        } catch (Exception e) {
            call.reject("Server error: " + e.getMessage());
        }
    }

    @PluginMethod
    public void stopServer(PluginCall call) {
        running = false;
        try {
            if (server != null) server.close();
        } catch (Exception ignored) {}

        call.resolve();
    }

    private void handleClient(Socket socket) {
        try {
            socket.setSoTimeout(120000);

            InputStream input = socket.getInputStream();
            OutputStream output = socket.getOutputStream();

            String request = readLine(input);
            if (request == null) {
                socket.close();
                return;
            }

            Map<String, String> headers = new HashMap<>();
            String line;

            while ((line = readLine(input)) != null && !line.isEmpty()) {
                int split = line.indexOf(':');
                if (split > 0) {
                    headers.put(
                        line.substring(0, split).trim().toLowerCase(),
                        line.substring(split + 1).trim()
                    );
                }
            }

            if (request.startsWith("GET /health")) {
                respond(output, 200, "{\"status\":\"ready\"}");
            } else if (request.startsWith("POST /upload")) {

                String lengthHeader = headers.get("content-length");
                if (lengthHeader == null) {
                    respond(output, 411, "{\"error\":\"Missing content length\"}");
                    socket.close();
                    return;
                }

                long length = Long.parseLong(lengthHeader);

                if (length < 0 || length > 1024L * 1024 * 1024) {
                    respond(output, 413, "{\"error\":\"File too large\"}");
                    socket.close();
                    return;
                }

                String filename = headers.getOrDefault("x-filename", "received-file");

                try {
                    filename = URLDecoder.decode(filename, "UTF-8");
                } catch (Exception ignored) {}

                filename = filename.replaceAll("[^a-zA-Z0-9._-]", "_");

                File folder = getContext().getExternalFilesDir(
                    Environment.DIRECTORY_DOWNLOADS
                );

                if (folder == null) folder = getContext().getFilesDir();

                if (!folder.exists()) folder.mkdirs();

                File destination = new File(folder, filename);

                if (destination.exists()) {
                    destination = new File(
                        folder,
                        System.currentTimeMillis() + "_" + filename
                    );
                }

                try (FileOutputStream file = new FileOutputStream(destination)) {
                    byte[] buffer = new byte[65536];
                    long remaining = length;

                    while (remaining > 0) {
                        int count = input.read(
                            buffer,
                            0,
                            (int) Math.min(buffer.length, remaining)
                        );

                        if (count == -1) throw new IOException("Incomplete upload");

                        file.write(buffer, 0, count);
                        remaining -= count;
                    }
                }

                String response = "{\"success\":true,\"name\":\"" +
                    destination.getName() + "\",\"bytes\":" + length + "}";

                respond(output, 200, response);

            } else {
                respond(output, 404, "{\"error\":\"Not found\"}");
            }

            socket.close();

        } catch (Exception e) {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    private String readLine(InputStream input) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int value;

        while ((value = input.read()) != -1) {
            if (value == '\n') break;
            if (value != '\r') line.write(value);
            if (line.size() > 8192) throw new IOException("Header too large");
        }

        if (value == -1 && line.size() == 0) return null;

        return line.toString("UTF-8");
    }

    private void respond(OutputStream output, int status, String body)
        throws IOException {

        byte[] data = body.getBytes("UTF-8");

        String response =
            "HTTP/1.1 " + status + " OK\r\n" +
            "Content-Type: application/json; charset=utf-8\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
            "Access-Control-Allow-Headers: Content-Type, X-Filename\r\n" +
            "Content-Length: " + data.length + "\r\n" +
            "Connection: close\r\n\r\n";

        output.write(response.getBytes("UTF-8"));
        output.write(data);
        output.flush();
    }

    private String findLocalIp() {
        try {
            Enumeration<NetworkInterface> interfaces =
                NetworkInterface.getNetworkInterfaces();

            while (interfaces.hasMoreElements()) {
                NetworkInterface network = interfaces.nextElement();

                if (!network.isUp() || network.isLoopback()) continue;

                Enumeration<InetAddress> addresses = network.getInetAddresses();

                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();

                    if (address instanceof Inet4Address &&
                        !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}

        return "0.0.0.0";
    }
}
