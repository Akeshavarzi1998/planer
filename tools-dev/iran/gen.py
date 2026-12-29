#!/usr/bin/env python3
"""Builds assets/iran.js (province outlines + cities with coordinates) from the plain data files of the npm packages
@code-plate/iran-cities (GeoNames CC BY 4.0, OpenStreetMap/geoBoundaries ODbL) and @msameim181/iran-map-core (GeoNames).
usage: gen.py <iran-cities/dist/data> <iran-map-core/dist/esm/data/countyCapitals.js> <out iran.js>"""
import json, sys, re, math, os
D, CC, OUT = sys.argv[1:4]
norm = lambda s: re.sub(r'[\s\u200c\-_\'’ـ]', '', s.replace('ي','ی').replace('ك','ک').replace('آ','ا').replace('أ','ا').replace('ئ','ی').replace('ة','ه').replace('ۀ','ه').replace('ؤ','و'))
P = json.load(open(D+'/provinces.json', encoding='utf8')); C = json.load(open(D+'/cities.json', encoding='utf8'))
G = json.load(open(D+'/iran-provinces.geojson', encoding='utf8'))
src = open(CC, encoding='utf8').read()
caps = {}
for m in re.finditer(r'"faName": "([^"]+)",\s*"provinceId": "([^"]+)".*?"latitude": ([\d.]+),\s*"longitude": ([\d.]+)', src, re.S):
    caps.setdefault(norm(m.group(1)), []).append((float(m.group(3)), float(m.group(4))))
# plain projection: x = longitude shrunk by cos(33°), y = latitude, 20 units per degree
K = math.cos(math.radians(33)); X0, Y0, S = 44.0, 39.85, 22
px = lambda lng: (lng-X0)*K*S; py = lambda lat: (Y0-lat)*S
def simp(pts, eps):
    if len(pts) < 3: return pts
    a, b = pts[0], pts[-1]; dx, dy = b[0]-a[0], b[1]-a[1]; L = math.hypot(dx, dy); best, bi = 0, 0
    for i in range(1, len(pts)-1):
        p = pts[i]; d = abs(dy*(p[0]-a[0])-dx*(p[1]-a[1]))/L if L else math.hypot(p[0]-a[0], p[1]-a[1])
        if d > best: best, bi = d, i
    return simp(pts[:bi+1], eps)[:-1]+simp(pts[bi:], eps) if best > eps else [a, b]
def inside(pt, polys):
    r = False
    for ring in polys:
        j = len(ring)-1
        for i in range(len(ring)):
            (xi, yi), (xj, yj) = ring[i], ring[j]
            if (yi > pt[1]) != (yj > pt[1]) and pt[0] < (xj-xi)*(pt[1]-yi)/(yj-yi)+xi: r = not r
            j = i
    return r
geo, raw = {}, {}
for f in G['features']:
    g = f['geometry']; polys = [g['coordinates']] if g['type'] == 'Polygon' else g['coordinates']
    raw[f['id']] = [p[0] for p in polys]; d = ''
    for p in polys:
        r = [(px(a), py(b)) for a, b in p[0]]
        xs = [q[0] for q in r]; ys = [q[1] for q in r]
        if (max(xs)-min(xs))*(max(ys)-min(ys)) < .6: continue
        h = len(r)//2; r = simp(r[:h+1], .12)[:-1]+simp(r[h:], .12)
        d += 'M'+' '.join('%.1f,%.1f' % q for q in r[:-1])+'z'
    geo[f['id']] = d
out, miss, filled = [], [], 0
for p in P:
    rows = []
    for c in C:
        if c['provinceId'] != p['id']: continue
        co = c.get('coordinates')
        if co: la, ln = co['lat'], co['lng']
        else:
            hit = [q for q in caps.get(norm(c['fa']), []) if inside((q[1], q[0]), raw[p['id']])]
            if len(hit) != 1: miss.append(p['fa']+'/'+c['fa']); continue
            la, ln = hit[0]; filled += 1
        rows.append([c['id'], c['fa'], c['nameEn'], round(la, 3), round(ln, 3)])
    cap = p['capitalId']; rows.sort(key=lambda r: (r[0] != cap, r[1].replace('آ', 'ا')))
    out.append({'id': p['id'], 'fa': p['fa'], 'en': p['nameEn'], 'd': geo[p['id']], 'c': rows})
xs = [float(a) for a in re.findall(r'(-?[\d.]+),', ''.join(geo.values()))]; ys = [float(a) for a in re.findall(r',(-?[\d.]+)', ''.join(geo.values()))]
vb = [math.floor(min(xs))-2, math.floor(min(ys))-2, math.ceil(max(xs)-min(xs))+4, math.ceil(max(ys)-min(ys))+4]
js = '/* Iran provinces and cities. Coordinates: GeoNames (CC BY 4.0). Outlines: geoBoundaries / (c) OpenStreetMap contributors (ODbL). Built by tools-dev/iran/gen.py */\nwindow.PLANNER_IRAN='+json.dumps({'vb': vb, 'k': [X0, Y0, round(K*S, 4), S], 'p': out}, ensure_ascii=False, separators=(',', ':'))+';\n'
open(OUT, 'w', encoding='utf8').write(js)
print('bytes', len(js.encode()), 'cities', sum(len(p['c']) for p in out), 'filled', filled, 'missing', len(miss)); print('، '.join(miss))
