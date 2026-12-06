import './style.css'

document.querySelector('#app').innerHTML = `
  <header class="topbar">
    <div class="logo">T<span>S</span></div>
    <div>
      <h2>TIDOR SHARE</h2>
      <small>OFFLINE FILE TRANSFER</small>
    </div>
    <div class="status"><i></i> OFFLINE</div>
  </header>

  <main>
    <section class="hero">
      <div class="orb">↗</div>
      <p class="eyebrow">WELCOME TO TIDOR SHARE</p>
      <h1>Share files.<br><span>Without limits.</span></h1>
      <p class="sub">Transfere fichye dirèkteman ant telefòn san entènèt.</p>
    </section>

    <section class="actions">
      <button class="action send" id="send">
        <span class="action-icon">↑</span>
        <strong>SEND</strong>
        <small>Voye fichye</small>
      </button>
      <button class="action receive" id="receive">
        <span class="action-icon">↓</span>
        <strong>RECEIVE</strong>
        <small>Resevwa fichye</small>
      </button>
    </section>

    <section class="connection">
      <div class="connection-icon">⌁</div>
      <div>
        <strong>Offline connection</strong>
        <p>Ready for local transfer</p>
      </div>
      <span class="dot"></span>
    </section>

    <h3 class="section-title">QUICK ACCESS</h3>
    <section class="quick">
      <div class="quick-item"><span>▧</span><p>Photos</p></div>
      <div class="quick-item"><span>▷</span><p>Videos</p></div>
      <div class="quick-item"><span>♫</span><p>Music</p></div>
      <div class="quick-item"><span>▤</span><p>Files</p></div>
    </section>

    <section class="history">
      <h3>Recent transfers</h3>
      <p>Pa gen transfè pou kounye a.</p>
    </section>
  </main>

  <nav class="bottom-nav">
    <div class="active">⌂<small>Home</small></div>
    <div>◷<small>History</small></div>
    <div>▦<small>Files</small></div>
    <div>◎<small>Profile</small></div>
  </nav>
`

document.querySelector('#send').onclick = () => {
  document.querySelector('#app').insertAdjacentHTML('beforeend',
    '<div class="notice" id="notice">📤 SEND: Pwochen etap la ap aktive seleksyon fichye.</div>')
}

document.querySelector('#receive').onclick = () => {
  document.querySelector('#app').insertAdjacentHTML('beforeend',
    '<div class="notice" id="notice">📥 RECEIVE: Pwochen etap la ap aktive resepsyon fichye.</div>')
}

// TIDOR SHARE - File selection
const picker = document.createElement('input')
picker.type = 'file'
picker.multiple = true
picker.hidden = true
picker.accept = '*/*'
document.body.appendChild(picker)

document.querySelector('#send').onclick = () => {
  picker.click()
}

picker.addEventListener('change', () => {
  const files = Array.from(picker.files || [])

  if (!files.length) return

  const notice = document.createElement('div')
  notice.className = 'notice'
  notice.textContent = '📤 ' + files.length + ' fichye chwazi: ' +
    files.map(file => file.name).join(', ')

  document.querySelector('#app').appendChild(notice)
  picker.value = ''
}
)
