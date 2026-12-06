"""Lay out a bundletool base module from an aapt2 --proto-format link output plus classes.dex.
Module layout: manifest/AndroidManifest.xml, dex/classes.dex, res/, assets/, resources.pb."""
import sys, zipfile
linked, dex, out = sys.argv[1:4]
with zipfile.ZipFile(linked) as z, zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as o:
    for n in z.namelist():
        if n.endswith('/'):
            continue
        data = z.read(n)
        if n == 'AndroidManifest.xml':
            o.writestr('manifest/AndroidManifest.xml', data)
        elif n.startswith(('res/', 'assets/')) or n == 'resources.pb':
            o.writestr(n, data)
        else:
            o.writestr('root/' + n, data)
            print('root:', n)
    o.write(dex, 'dex/classes.dex')
