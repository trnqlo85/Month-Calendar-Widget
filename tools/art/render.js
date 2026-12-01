const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');
const res = path.resolve(__dirname, '../../res');
(async () => {
  const b = await chromium.launch();
  async function svg(file, px, out) {
    const p = await b.newPage({ viewport: { width: px, height: px }, deviceScaleFactor: 1 });
    const s = fs.readFileSync(path.join(__dirname, file), 'utf8').replace('<svg ', `<svg width="${px}" height="${px}" `);
    await p.setContent(`<html><body style="margin:0;background:transparent">${s}</body></html>`);
    await p.screenshot({ path: out, omitBackground: true, clip: { x: 0, y: 0, width: px, height: px } });
    await p.close();
  }
  const sizes = { mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192 };
  for (const [d, px] of Object.entries(sizes)) await svg('icon_legacy.svg', px, `${res}/mipmap-${d}/ic_launcher.png`);
  await svg('icon_fg.svg', 432, `${res}/drawable-nodpi/ic_launcher_fg.png`);
  const p = await b.newPage({ viewport: { width: 340, height: 190 }, deviceScaleFactor: 2.5 });
  await p.goto('file://' + path.join(__dirname, 'preview.html'));
  await (await p.$('#w')).screenshot({ path: `${res}/drawable-nodpi/widget_preview.png`, omitBackground: true });
  await b.close();
})();
