#!/usr/bin/env python3
"""Adds seas and province name positions to assets/iran.js (run after gen.py).
Seas: Natural Earth 1:10m land (public domain), from the npm package world-atlas, file land-10m.json.
usage: labels.py <land-10m.json> <bold ttf> <iran.js>   needs shapely and Pillow with raqm"""
import json, re, sys
from shapely.geometry import Polygon, box, Point
from shapely.ops import unary_union
from shapely import affinity
from shapely.prepared import prep
from PIL import ImageFont
LAND, TTF, JS = sys.argv[1:4]
txt = open(JS, encoding='utf8').read(); head, body = txt.split('window.PLANNER_IRAN=', 1); D = json.loads(body.rstrip().rstrip(';'))
X0, Y0, KX, KY = D['k']; VB = D['vb'] = [-2, -1, 361, 339]
# ---- seas = the view minus land, grown a little under the provinces so that no gap shows at the coast
T = json.load(open(LAND)); sx, sy = T['transform']['scale']; tx, ty = T['transform']['translate']; arcs = []
for a in T['arcs']:
    x = y = 0; r = []
    for dx, dy in a: x += dx; y += dy; r.append((x*sx+tx, y*sy+ty))
    arcs.append(r)
def ring(ids):
    o = []
    for i in ids: a = arcs[i] if i >= 0 else arcs[~i][::-1]; o += a[1:] if o else a
    return [((a-X0)*KX, (Y0-b)*KY) for a, b in o]
view = box(VB[0]-60, VB[1]-60, VB[0]+VB[2]+60, VB[1]+VB[3]+60); land = []
def geoms(g): return g['geometries'] if g['type'] == 'GeometryCollection' else [g]
for g in geoms(T['objects']['land']):
    for poly in (g['arcs'] if g['type'] == 'MultiPolygon' else [g['arcs']]):
        r = [ring(q) for q in poly]; xs = [p[0] for p in r[0]]; ys = [p[1] for p in r[0]]
        if max(xs) < view.bounds[0] or min(xs) > view.bounds[2] or max(ys) < view.bounds[1] or min(ys) > view.bounds[3]: continue
        land.append(Polygon(r[0], r[1:]).buffer(0).intersection(view))
def shape(d): return unary_union([Polygon([tuple(map(float, p.split(','))) for p in s.strip('z ').split(' ')]).buffer(0) for s in d.split('M') if s])
S = {p['id']: shape(p['d']) for p in D['p']}; iran = unary_union(list(S.values())).buffer(.3)
sea = view.difference(unary_union(land)); sea = [g for g in getattr(sea, 'geoms', [sea]) if g.area > 900]
sea = unary_union(sea); sea = sea.union(sea.buffer(5).intersection(iran.buffer(2.5))).simplify(.35)
d = ''
for g in getattr(sea, 'geoms', [sea]):
    for r in [g.exterior]+list(g.interiors):
        if Polygon(r).area > 1.5: d += 'M'+' '.join('%.1f,%.1f' % q for q in list(r.coords)[:-1])+'z'
D['w'] = d
# name, English name, x, y, size, turn
D['s'] = json.loads(open(__file__.replace('labels.py', 'seas.json'), encoding='utf8').read())
# ---- a place inside each province where its name fits best
F = ImageFont.truetype(TTF, 100, layout_engine=ImageFont.Layout.RAQM)
SPLIT = {'چهارمحال و بختیاری': ['چهارمحال و|بختیاری'], 'کهگیلویه و بویراحمد': ['کهگیلویه و|بویراحمد'], 'سیستان و بلوچستان': ['سیستان و|بلوچستان'],
 'Chaharmahal and Bakhtiari': ['Chaharmahal|and Bakhtiari'], 'Kohgiluyeh and Boyer-Ahmad': ['Kohgiluyeh and|Boyer-Ahmad', 'Kohgiluyeh|and Boyer-|Ahmad'], 'Sistan and Baluchestan': ['Sistan and|Baluchestan']}
CAP = 11
def place(p, name, low, taken):
    s = S[p['id']]; s = max(getattr(s, 'geoms', [s]), key=lambda g: g.area); x0, y0, x1, y1 = s.bounds; opts = SPLIT.get(name) or ([name] + ([name.replace(' ', '|')] if ' ' in name else [])); best = None
    for o in opts:
        L = o.split('|'); w = max(F.getlength(t) for t in L)/100; n = len(L); z = CAP
        while z >= low:
            W, H = w*z+.8, (n*1.12-.12)*z*.86
            hit = None; pr = prep(s)
            for i in range(1, 40):
                for j in range(1, 40):
                    cx, cy = x0+(x1-x0)*i/40, y0+(y1-y0)*j/40; b = box(cx-W/2, cy-H/2, cx+W/2, cy+H/2)
                    if any(b.intersects(q) for q in taken): continue
                    out = 0 if pr.contains(b) else b.difference(s).area/b.area
                    if out > (.0 if z > low else 1): continue
                    m = (out, -min(b.exterior.distance(s.exterior), 3) if not out else 0, (cx-s.centroid.x)**2+(cy-s.centroid.y)**2)
                    if hit is None or m < hit[0]: hit = (m, cx, cy, b)
            if hit:
                c = (hit[0][0], -z, n, hit, L)
                if best is None or c[:3] < best[:3]: best = c
                break
            z -= .25
    return best
for key, nm, low in (('l', 'fa', 8), ('e', 'en', 6)):
    taken = []
    for p in sorted(D['p'], key=lambda p: S[p['id']].area):
        o, z, n, h, L = place(p, p[nm], low, taken); taken.append(h[3]); p[key] = [round(h[1], 1), round(h[2], 1), -z, '|'.join(L)]
        if o: print(p[nm], 'outside %.0f%%' % (o*100), 'size', -z)
open(JS, 'w', encoding='utf8').write(re.sub(r'(ODbL\)\.)(?: Seas: [^.]*\.)?', r'\1 Seas: Natural Earth.', head)+'window.PLANNER_IRAN='+json.dumps(D, ensure_ascii=False, separators=(',', ':'))+';\n')
print('sizes fa', sorted(p['l'][2] for p in D['p'])[:12], 'en', sorted(p['e'][2] for p in D['p'])[:12], 'sea bytes', len(d))
