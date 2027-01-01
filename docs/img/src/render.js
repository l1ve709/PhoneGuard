// Builds the README pictures from the "README screenshots" workflow's artifacts.
//   gh run download <run id> -D shots
//   node docs/img/src/render.js shots [path to Chrome]
const fs = require('fs'), os = require('os'), path = require('path');
const { execFileSync } = require('child_process');
const { pathToFileURL } = require('url');

const shots = path.resolve(process.argv[2] || 'shots');
const chrome = process.argv[3] || 'google-chrome';
const out = path.resolve(__dirname, '..');
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'readme-'));

const T = {
  en: {
    title: 'Your phone<br><b>guards itself.</b>',
    sub: 'Free, open-source anti-theft for Android.<br>Works over plain SMS. No account, no server.',
    tags: ['Locate', 'Siren', 'Intruder photo', 'Lock', 'Wipe'],
    name: 'My phone', day: 'Today 21:46',
    chat: [
      ['me', '482913 locate'],
      ['it', '📍 Location: <u>https://maps.google.com/?q=41.0082,28.9784</u><br>Time: 1/2/27, 9:47:03 PM'],
      ['me', '482913 alarm'],
      ['it', '🔔 SIREN STARTED! Send PIN stop to turn it off.'],
      ['me', '482913 lock'],
      ['it', '🔒 Screen locked.'],
      ['me', '482913 photo'],
      ['it', '📸 Photo taken and stored encrypted on the phone.'],
      ['day', 'Today 22:10'],
      ['it', '🚨 PhoneGuard: a new SIM card was inserted (T-Mobile).'],
    ],
  },
  tr: {
    title: 'Telefonunuz<br><b>kendini korur.</b>',
    sub: 'Android için ücretsiz, açık kaynak hırsızlık koruması.<br>SMS ile çalışır. Hesap yok, sunucu yok.',
    tags: ['Konum', 'Siren', 'Hırsız fotoğrafı', 'Kilit', 'Silme'],
    name: 'Telefonum', day: 'Bugün 21:46',
    chat: [
      ['me', '482913 konum'],
      ['it', '📍 Konum: <u>https://maps.google.com/?q=41.0082,28.9784</u><br>Zaman: 2.01.2027 21:47:03'],
      ['me', '482913 alarm'],
      ['it', '🔔 SİREN BAŞLADI! Kapatmak için: PIN durdur'],
      ['me', '482913 kilit'],
      ['it', '🔒 Ekran kilitlendi.'],
      ['me', '482913 foto'],
      ['it', '📸 Fotoğraf çekildi ve telefonda şifreli olarak saklandı.'],
      ['day', 'Bugün 22:10'],
      ['it', '🚨 PhoneGuard: yeni bir SIM kart takıldı (Turkcell).'],
    ],
  },
};

const css = `
*{box-sizing:border-box;margin:0}
body{font-family:"Segoe UI",Roboto,"Noto Sans",sans-serif;-webkit-font-smoothing:antialiased}
.phone{width:400px;height:817px;padding:11px;border-radius:52px;background:#101715;box-shadow:inset 0 0 0 2px #3a4642}
.screen{width:100%;height:100%;border-radius:42px;overflow:hidden;position:relative;background:#f4f7f5}
/* leaves out the status bar, which emulators do not draw reliably */
.screen img{width:100%;display:block;margin-top:-45px}
.chat{padding:22px 16px;display:flex;flex-direction:column;gap:10px;font-size:16.5px;line-height:1.38;color:#17211d}
.chat h1{font-size:20px;font-weight:600;text-align:center;padding:12px 0 14px;margin:0 -16px 4px;border-bottom:1px solid #dde5e1}
.day{text-align:center;font-size:13px;color:#61706a;margin-top:6px}
.me,.it{max-width:84%;padding:10px 15px;border-radius:20px;overflow-wrap:anywhere}
.me{align-self:flex-end;background:#0b5d41;color:#fff;border-bottom-right-radius:5px}
.it{align-self:flex-start;background:#e1e9e5;border-bottom-left-radius:5px}
.it u{color:#0b5d41}
.banner{width:1280px;height:640px;position:relative;overflow:hidden;background:#0b3d2e;color:#fff}
.copy{position:absolute;left:72px;top:92px;width:640px}
.brand{display:flex;align-items:center;gap:14px;font-size:30px;font-weight:600}
.copy h1{font-size:74px;line-height:1.06;letter-spacing:-.025em;font-weight:700;margin:40px 0 24px}
.copy h1 b{color:#2fe07f;font-weight:700}
.copy p{font-size:23px;line-height:1.45;color:#cfe3da}
.tags{display:flex;gap:26px;margin-top:38px;font-size:19px;font-weight:600;color:#2fe07f}
.banner .phone{position:absolute;box-shadow:inset 0 0 0 2px #4c5b55,0 24px 60px #0008}
.one{right:330px;top:150px;transform:scale(.72) rotate(-5deg);transform-origin:top right}
.two{right:56px;top:54px;transform:scale(.8) rotate(4deg);transform-origin:top right}`;

const logo = `<svg width="52" height="52" viewBox="30 22 48 62"><path fill="#00c853" d="M54,26 L34,34 V50 C34,64 42,74 54,80 C66,74 74,64 74,50 V34 Z"/><path fill="#fff" d="M51.5,60 L45,53.5 L47.6,50.9 L51.5,54.8 L60.4,45.9 L63,48.5 Z"/></svg>`;

const shot = (lang, name) => {
  const file = path.join(shots, `screenshots-${lang}`, name + '.png');
  if (!fs.existsSync(file) || !fs.statSync(file).size) throw new Error(`missing screenshot: ${file}`);
  return `<img src="${pathToFileURL(file)}">`;
};
const phone = (inner, cls = '') => `<div class="phone ${cls}"><div class="screen">${inner}</div></div>`;
const chat = t => `<div class="chat"><h1>${t.name}</h1><div class="day">${t.day}</div>${t.chat.map(([c, x]) => `<div class="${c}">${x}</div>`).join('')}</div>`;

function render(file, width, height, scale, body) {
  const html = path.join(tmp, 'page.html');
  fs.writeFileSync(html, `<!doctype html><meta charset="utf-8"><style>${css}</style>${body}`);
  const target = path.join(out, file);
  fs.mkdirSync(path.dirname(target), { recursive: true });
  execFileSync(chrome, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--default-background-color=00000000',
    `--user-data-dir=${path.join(tmp, 'profile')}`, `--force-device-scale-factor=${scale}`,
    `--window-size=${width},${height}`, `--screenshot=${target}`, pathToFileURL(html).href], { stdio: 'ignore' });
  console.log(file, Math.round(fs.statSync(target).size / 1024) + ' KB');
}

for (const [lang, t] of Object.entries(T)) {
  render(`${lang}/banner.png`, 1280, 640, 1, `<div class="banner"><div class="copy"><div class="brand">${logo}PhoneGuard</div>
    <h1>${t.title}</h1><p>${t.sub}</p><div class="tags">${t.tags.map(x => `<span>${x}</span>`).join('')}</div></div>
    ${phone(shot(lang, 'main'), 'one')}${phone(chat(t), 'two')}</div>`);
  render(`${lang}/sms.png`, 400, 817, 1.5, phone(chat(t)));
  for (const name of ['wizard', 'main', 'main-dark', 'notifications', 'siren', 'remote']) {
    render(`${lang}/${name}.png`, 400, 817, 1.5, phone(shot(lang, name)));
  }
}
fs.rmSync(tmp, { recursive: true, force: true });
