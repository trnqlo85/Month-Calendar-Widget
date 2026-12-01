const { chromium } = require('playwright');
const path = require('path');
const out = path.resolve(__dirname, '../../screenshots');
(async () => {
  const b = await chromium.launch();
  for (const [mode, file, w, h] of [['home', 'home-screen.png', 360, 800], ['settings', 'settings.png', 360, 800], ['themes', 'themes.png', 1080, 300]]) {
    const p = await b.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: mode === 'themes' ? 2 : 3 });
    await p.goto('file://' + path.join(__dirname, 'screens.html') + '#' + mode);
    await p.evaluate(() => document.fonts.ready);
    await (await p.$('#shot')).screenshot({ path: path.join(out, file) });
    await p.close();
  }
  await b.close();
})();
