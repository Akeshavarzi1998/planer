/* Support for old Android System WebViews (Android 7 to 9 tablets and phones that never updated it).
 * Plain ES5 on purpose: this file must parse everywhere. On a current WebView every feature test
 * passes and nothing here changes the page. It must load after the page's <style> blocks. */
(function () {
  'use strict';
  var root = document.documentElement;

  /* ---------- JavaScript that old engines lack ---------- */
  if (!Object.fromEntries) {
    Object.fromEntries = function (list) {
      var o = {};
      Array.from(list).forEach(function (p) { o[p[0]] = p[1]; });
      return o;
    };
  }
  if (!String.prototype.padStart) {
    String.prototype.padStart = function (len, fill) {
      var s = String(this), f = fill === undefined ? ' ' : String(fill), pad = '';
      while (f && s.length + pad.length < len) pad += f;
      return pad.slice(0, Math.max(0, len - s.length)) + s;
    };
  }
  if (!Element.prototype.scrollTo) {
    Element.prototype.scrollTo = function (x, y) {
      var o = x && typeof x === 'object' ? x : { left: x, top: y };
      if (o.left !== undefined) this.scrollLeft = o.left;
      if (o.top !== undefined) this.scrollTop = o.top;
    };
  }

  /* ---------- if the page's own script cannot run, say so instead of showing dead buttons ---------- */
  window.addEventListener('load', function () {
    if (window.__plannerScriptOk) return;
    root.classList.remove('booting');
    var d = document.createElement('div');
    d.id = 'oldWebView';
    d.setAttribute('style', 'position:fixed;top:0;left:0;right:0;bottom:0;z-index:9999;background:#FAFAF7;color:#1E2A24;padding:80px 28px;text-align:center;font-size:16px;line-height:2;');
    d.textContent = 'برای اجرای برنامه‌ریز، برنامه‌های «Android System WebView» و «Google Chrome» را در این دستگاه به‌روز کنید و دوباره برنامه را باز کنید. اطلاعات شما سر جایش است.';
    document.body.appendChild(d);
  });

  /* ---------- CSS that old engines lack ---------- */
  if (!window.CSS || !CSS.supports) return;
  function ok(p, v) { return CSS.supports(p, v); }
  var need = {
    mix: !ok('color', 'color-mix(in srgb, red 50%, blue)'),
    ratio: !ok('aspect-ratio', '1 / 1'),
    inset: !ok('inset', '0'),
    logical2: !ok('margin-inline', '1px'),
    logical1: !ok('margin-inline-start', '1px'),
    flexGap: !ok('appearance', 'none'),       // both arrived in Chrome 84; "gap" itself cannot be tested for flex
    gridGap: !ok('gap', '1px'),
    math: !ok('width', 'min(1px, 2px)'),
    env: !ok('width', 'env(x, 1px)')
  };
  var any = false;
  for (var k in need) if (need[k]) any = true;
  if (!any) return;

  var rtl = true;
  try {
    var lang = JSON.parse(localStorage.getItem('plannerPrefs') || '{}').lang;
    rtl = !(lang === 'en' || lang === 'ru');
  } catch (e) { /* Persian */ }
  var START = rtl ? 'right' : 'left', END = rtl ? 'left' : 'right';

  /* "a b c" -> ["a","b","c"], keeping calc(...) whole */
  function split(v, sep) {
    var out = [], cur = '', depth = 0, i, c;
    for (i = 0; i < v.length; i++) {
      c = v.charAt(i);
      if (c === '(') depth++;
      if (c === ')') depth--;
      if (!depth && (sep === ' ' ? /\s/.test(c) : c === sep)) { if (cur.trim()) out.push(cur.trim()); cur = ''; }
      else cur += c;
    }
    if (cur.trim()) out.push(cur.trim());
    return out;
  }
  /* replaces every name(...) call; fn gets the text between the brackets */
  function calls(s, name, fn) {
    var at = 0, i, j, depth, r;
    while ((i = s.indexOf(name + '(', at)) >= 0) {
      if (i && /[\w-]/.test(s.charAt(i - 1))) { at = i + 1; continue; }
      depth = 0;
      for (j = i + name.length; j < s.length; j++) {
        if (s.charAt(j) === '(') depth++;
        if (s.charAt(j) === ')' && !--depth) break;
      }
      r = fn(s.slice(i + name.length + 1, j));
      s = s.slice(0, i) + r + s.slice(j + 1);
      at = i + r.length;
    }
    return s;
  }
  function px(v) {
    var probe = document.createElement('div');
    probe.setAttribute('style', 'position:absolute;visibility:hidden;width:' + v);
    root.appendChild(probe);
    var w = probe.getBoundingClientRect().width;
    root.removeChild(probe);
    return w;
  }

  var mixes = [];
  function mixVar(body) {
    var i = mixes.indexOf(body);
    if (i < 0) i = mixes.push(body) - 1;
    return 'var(--cm' + i + ')';
  }

  var flexSel = {}, colSel = {}, wrapSel = {};
  function each(sel, fn) { split(sel.trim(), ',').forEach(function (s) { if (s) fn(s); }); }
  function tail(s) { var p = split(s.replace(/>/g, ' '), ' '); return p[p.length - 1]; }
  function scan(css) {
    css.replace(/([^{};]*)\{([^{}]*)\}/g, function (m, sel, body) {
      var flex = /display\s*:\s*(inline-)?flex/.test(body), col = /flex-(direction|flow)\s*:[^;]*column/.test(body), wrap = /flex-(wrap|flow)\s*:\s*[^;]*\bwrap/.test(body);
      if (flex || col || wrap) each(sel, function (s) { var t = tail(s); if (flex) flexSel[t] = 1; if (col) colSel[t] = 1; if (wrap) wrapSel[t] = 1; });
      return m;
    });
  }
  function gapRules(sel, value) {
    var imp = /!important/.test(value) ? ' !important' : '', g = split(value.replace('!important', ''), ' ');
    var row = g[0], colg = g[1] || g[0], out = '';
    each(sel, function (s) {
      var t = tail(s);
      if (!flexSel[t] || s.indexOf('::') >= 0) return;
      if (wrapSel[t]) out += s + ' > *{-webkit-margin-end:' + colg + imp + ';margin-top:calc(' + row + ' / 2)' + imp + ';margin-bottom:calc(' + row + ' / 2)' + imp + ';}\n';
      else if (colSel[t]) out += s + ' > * + *{margin-top:' + row + imp + ';}\n';
      else out += s + ' > * + *{-webkit-margin-start:' + colg + imp + ';}\n';
    });
    return out;
  }

  function rewrite(css) {
    if (need.mix) css = calls(css, 'color-mix', mixVar);
    if (need.env) css = calls(css, 'env', function (b) { return split(b, ',')[1] || '0px'; });
    // before Chrome 76-79 the variable font gets wrong letter widths (gaps inside words): use its two fixed weights
    if (need.flexGap) {
      css = css.replace(/@font-face\s*\{[^{}]*Vazirmatn\.woff2[^{}]*\}/, function (whole) {
        return ['400', '700 900'].map(function (w, i) {
          return "@font-face{font-family:'Vazirmatn';src:url('wfonts/vazirmatn" + (i ? '_bold' : '') + ".ttf');font-weight:" + (need.math ? w.split(' ')[0] : w) + ';font-display:swap;}';
        }).join('\n');
      });
    }
    if (need.math) {
      ['min', 'max'].forEach(function (f) {
        css = calls(css, f, function (b) {
          var n = split(b, ',').map(px);
          return Math[f].apply(Math, n) + 'px';
        });
      });
    }
    return css.replace(/([^{};]*)\{([^{}]*)\}/g, function (m, sel, body) {
      var before = '', after = '';
      function decl(name, fn) {
        body = body.replace(new RegExp('(^|[;\\s])' + name + '\\s*:\\s*([^;]+)', 'g'), function (x, pre, v) { return pre + fn(v.trim()); });
      }
      function imp(v) { return /!important/.test(v) ? ' !important' : ''; }
      function pair(v) { var p = split(v.replace('!important', ''), ' '); return [p[0], p[1] || p[0], imp(v)]; }
      if (need.flexGap) { body.replace(/(^|[;\s])gap\s*:\s*([^;]+)/g, function (x, pre, v) { before += gapRules(sel, v.trim()); return x; }); }
      if (need.gridGap) decl('gap', function (v) { return 'grid-gap:' + v; });
      if (need.ratio && /(^|[;\s])aspect-ratio\s*:\s*1\s*\/\s*1/.test(body)) {
        each(sel, function (s) { after += '\n' + s + '::before{content:"";float:left;width:0;padding-top:100%;}'; });
      }
      if (need.inset) {
        decl('inset', function (v) {
          var i = imp(v), p = split(v.replace('!important', ''), ' '), t = p[0], r = p[1] || t, b = p[2] || t, l = p[3] || r;
          return 'top:' + t + i + ';right:' + r + i + ';bottom:' + b + i + ';left:' + l + i;
        });
        decl('inset-inline-start', function (v) { return START + ':' + v; });
        decl('inset-inline-end', function (v) { return END + ':' + v; });
      }
      if (need.logical2) {
        ['margin', 'padding'].forEach(function (n) {
          decl(n + '-inline', function (v) { var p = pair(v); return '-webkit-' + n + '-start:' + p[0] + p[2] + ';-webkit-' + n + '-end:' + p[1] + p[2]; });
        });
      }
      if (need.logical1) {
        body = body.replace(/(^|[;\s])(margin|padding|border)-inline-(start|end)/g, '$1-webkit-$2-$3');
      }
      return before + sel + '{' + body + '}' + after;
    });
  }

  var sheets = [].slice.call(document.querySelectorAll('style')), texts = sheets.map(function (s) {
    return s.textContent.replace(/\/\*[\s\S]*?\*\//g, '');
  });
  texts.forEach(scan);
  sheets.forEach(function (s, i) { var t = rewrite(texts[i]); if (t !== texts[i]) s.textContent = t; });
  if (need.flexGap) {
    // no :focus-visible (taps draw a focus ring on buttons), and no background blur before Chrome 76, so sheets must be solid
    var extra = document.createElement('style');
    extra.textContent = 'button:focus,[role=button]:focus{outline:none;}'
      + (ok('backdrop-filter', 'blur(1px)') ? '' : 'body.glass .sheet{background:#FAFBF7;}body.glass.dark .sheet{background:#181E1C;}');
    document.head.appendChild(extra);
  }
  if (!mixes.length) return;

  /* color-mix(): each mix became a variable; its value follows the accent colour, theme and past-day strength */
  var probe, last = {};
  function rgba(color) {
    probe.style.color = '';
    probe.style.color = color;
    var n = (getComputedStyle(probe).color.match(/[\d.]+/g) || [0, 0, 0]).map(Number);
    return [n[0], n[1], n[2], n.length > 3 ? n[3] : 1];
  }
  function paint() {
    var host = document.body || root;
    if (!probe) { probe = document.createElement('i'); probe.setAttribute('style', 'display:none'); }
    if (probe.parentNode !== host) host.appendChild(probe);
    var past = parseFloat(getComputedStyle(root).getPropertyValue('--pastA'));
    if (isNaN(past)) past = 0.55;
    mixes.forEach(function (body, i) {
      var part = split(body, ','), first = split(part[1], ' '), pc = first.pop();
      var cm = /\*\s*([\d.]+)%/.exec(pc), p = (cm ? past * parseFloat(cm[1]) : parseFloat(pc)) / 100;
      var a = rgba(first.join(' ')), b = part[2] === 'transparent' ? [0, 0, 0, 0] : rgba(part[2]);
      var al = a[3] * p + b[3] * (1 - p), c = [0, 1, 2].map(function (j) {
        return al ? Math.round((a[j] * a[3] * p + b[j] * b[3] * (1 - p)) / al) : 0;
      });
      var v = 'rgba(' + c.join(',') + ',' + Math.round(al * 1000) / 1000 + ')';
      if (last[i] !== v) { last[i] = v; root.style.setProperty('--cm' + i, v); }
    });
  }
  paint();
  var obs = new MutationObserver(paint);
  obs.observe(root, { attributes: true, attributeFilter: ['class', 'style'] });
  document.addEventListener('DOMContentLoaded', function () {
    paint();
    obs.observe(document.body, { attributes: true, attributeFilter: ['class'] });
  });
})();
