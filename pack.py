#!/usr/bin/env python3
import sys, zipfile, os

apk, dex, out = sys.argv[1], sys.argv[2], sys.argv[3]
assets_dir = sys.argv[4] if len(sys.argv) > 4 else None
with zipfile.ZipFile(apk, 'r') as src, zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as dst:
    for item in src.infolist():
        if item.filename == 'classes.dex':
            continue
        dst.writestr(item, src.read(item.filename))
    dst.write(dex, 'classes.dex')
    if assets_dir and os.path.isdir(assets_dir):
        for root, _, files in os.walk(assets_dir):
            for f in files:
                full = os.path.join(root, f)
                rel = os.path.relpath(full, assets_dir).replace(os.sep, '/')
                dst.write(full, 'assets/' + rel)
print(f"packed {out} ({os.path.getsize(out)} bytes)")
