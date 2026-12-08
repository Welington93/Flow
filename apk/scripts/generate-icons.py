#!/usr/bin/env python3
"""Generate Android launcher icons + splash screens for the Flow APK
from the repo-root icons (icons/icon-512.png and icons/icon-512-maskable.png).
Used by CI (.github/workflows/build-apk.yml) because binary PNGs are not
committed under apk/. Run from the apk/ folder:
    python3 scripts/generate-icons.py
"""
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPO_ROOT = os.path.dirname(ROOT)
RES = os.path.join(ROOT, 'android', 'app', 'src', 'main', 'res')


def main():
    icon_path = os.path.join(REPO_ROOT, 'icons', 'icon-512.png')
    mask_path = os.path.join(REPO_ROOT, 'icons', 'icon-512-maskable.png')
    if not os.path.exists(icon_path):
        print('missing', icon_path, file=sys.stderr)
        return 1
    icon = Image.open(icon_path).convert('RGBA')
    mask = Image.open(mask_path).convert('RGBA') if os.path.exists(mask_path) else icon

    sizes = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}
    for d, s in sizes.items():
        icon.resize((s, s), Image.LANCZOS).save(f'{RES}/mipmap-{d}/ic_launcher.png')
        icon.resize((s, s), Image.LANCZOS).save(f'{RES}/mipmap-{d}/ic_launcher_round.png')
        mask.resize((s, s), Image.LANCZOS).save(f'{RES}/mipmap-{d}/ic_launcher_foreground.png')

    bg = (250, 243, 223, 255)
    splash_sizes = {'mdpi': (320, 470), 'hdpi': (480, 640), 'xhdpi': (720, 960),
                    'xxhdpi': (1080, 1440), 'xxxhdpi': (1440, 1920)}
    for d, (w, h) in splash_sizes.items():
        for orient, (W, H) in (('port', (w, h)), ('land', (h, w))):
            img = Image.new('RGBA', (W, H), bg)
            iw = int(W * 0.45)
            ic = icon.resize((iw, iw), Image.LANCZOS)
            img.alpha_composite(ic, ((W - iw) // 2, (H - iw) // 2))
            img.convert('RGB').save(f'{RES}/drawable-{orient}-{d}/splash.png')
    img = Image.new('RGBA', (720, 960), bg)
    ic = icon.resize((324, 324), Image.LANCZOS)
    img.alpha_composite(ic, (198, 318))
    img.convert('RGB').save(f'{RES}/drawable/splash.png')
    print('icons generated')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
