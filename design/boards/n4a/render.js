const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1020, height: 800 }, deviceScaleFactor: 2 });
  await p.goto('file://' + __dirname + '/options.html');
  const secs = await p.$$('.sec'); let i = 0;
  for (const s of secs) await s.screenshot({ path: __dirname + `/n4a-${['P','F','B','answer'][i++]}.png` });
  await p.pdf({ path: __dirname + '/n4a-options.pdf', width: '1020px', height: '860px', printBackground: true });
  await b.close();
})();
