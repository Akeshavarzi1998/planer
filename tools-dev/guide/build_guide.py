#!/usr/bin/env python3
"""Writes the illustrated guide (chapters.py) into the guide sheet of index.html, between the GUIDE markers.
Screenshots: assets/guide/*.webp, made with drv.js + plan.js (puppeteer, demo seed)."""
import os, re, sys, html
here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, here)
import chapters
root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, '..', '..')
f = os.path.join(root, 'app', 'src', 'main', 'assets', 'index.html')
FA = '۰۱۲۳۴۵۶۷۸۹'
fa = lambda n: ''.join(FA[int(c)] for c in str(n))
toc = []; secs = []
for i, (cid, icon, title, summary, body) in enumerate(chapters.CH):
    toc.append(f'<button class="gTocItem" type="button" data-ch="{i}"><span class="gTocN">{fa(i+1)}</span>'
               f'<span class="gTocI">{icon}</span><span class="gTocT"><b>{title}</b><small>{summary}</small></span></button>')
    secs.append(f'<section class="gCh" data-ch="{i}" data-id="{cid}" hidden><div class="gKicker">فصل {fa(i+1)} از {fa(len(chapters.CH))}</div>'
                f'<h3>{icon} {title}</h3>{body}</section>')
block = ('<!--GUIDE:BEGIN-->\n'
 '    <div class="gIntro">راهنمای تصویری همهٔ بخش‌های برنامه، همراه با اصول برنامه‌ریزی. هر فصل را که خواستید باز کنید.</div>\n'
 '    <div id="gToc" data-notr>' + ''.join(toc) + '</div>\n'
 '    <div id="gView" data-notr hidden>' + ''.join(secs) +
 '<div class="gNav"><button type="button" class="gNavBtn" id="gPrev"></button><button type="button" class="gNavBtn gTocBtn" id="gTocBtn">☰ فهرست فصل‌ها</button><button type="button" class="gNavBtn" id="gNext"></button></div></div>\n'
 '    <!--GUIDE:END-->')
s = open(f, encoding='utf8').read()
s2, n = re.subn(r'<!--GUIDE:BEGIN-->.*?<!--GUIDE:END-->', lambda m: block, s, flags=re.S)
if n != 1: sys.exit('GUIDE markers not found')
import json
titles = "const GUIDE_TITLES = " + json.dumps([c[2] for c in chapters.CH], ensure_ascii=False) + ";"
s2 = re.sub(r"const GUIDE_TITLES = \[.*?\];", lambda m: titles, s2, flags=re.S)
open(f, 'w', encoding='utf8').write(s2)
print('chapters', len(chapters.CH), 'bytes', len(block))
