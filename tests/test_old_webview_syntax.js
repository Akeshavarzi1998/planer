// Old WebViews reject the whole page script over one newer token (that made 3.3.3.3 open but do nothing on Android 9).
const fs = require('fs'), path = require('path'), acorn = require('acorn');
const dir = path.join(__dirname, '../app/src/main/assets');
const html = fs.readFileSync(path.join(dir, 'index.html'), 'utf8');
const re = /<script>([\s\S]*?)<\/script>/g; let m, n = 0;
while ((m = re.exec(html))) {
  const line = html.slice(0, m.index).split('\n').length;
  try { acorn.parse(m[1], { ecmaVersion: 2017 }); n++; }
  catch (e) { console.error(`FAIL index.html:${line + (e.loc ? e.loc.line - 1 : 0)} needs a newer engine than ES2017: ${e.message}`); process.exit(1); }
}
acorn.parse(fs.readFileSync(path.join(dir, 'compat.js'), 'utf8'), { ecmaVersion: 5 });
for (const f of ['jsQR.js', 'qrcode.js']) acorn.parse(fs.readFileSync(path.join(dir, 'vendor', f), 'utf8'), { ecmaVersion: 2017 });
if (!html.includes('<script src="./compat.js"></script>')) { console.error('FAIL compat.js is not loaded'); process.exit(1); }
console.log(`PASS page scripts (${n}) parse as ES2017, compat.js as ES5`);
