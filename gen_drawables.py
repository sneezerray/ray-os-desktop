#!/usr/bin/env python3
import os

D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "res", "drawable")
os.makedirs(D, exist_ok=True)

R, B, G, Y = "#FFEA4335", "#FF4285F4", "#FF34A853", "#FFFBBC05"
D1, D2, D3 = "#F2202124", "#F2191B20", "#F2121418"
STROKE = "#38FFFFFF"


def shape(c1, c2, c3, radius, angle=0, stroke=None, sw=1):
    center = f' android:centerColor="{c3}"' if c3 else ""
    parts = ['<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">',
             f'  <corners android:radius="{radius}dp" />',
             f'  <gradient android:startColor="{c1}"{center} android:endColor="{c2}" android:angle="{angle}" />']
    if stroke:
        parts.append(f'  <stroke android:width="{sw}dp" android:color="{stroke}" />')
    parts.append('</shape>')
    return "\n".join(parts) + "\n"


def glass(radius=24, border=True):
    outer = shape(R, G, B, radius, 0) if border else shape(STROKE, STROKE, None, radius)
    inner = shape(D1, D3, D2, max(radius - 2, 1), 270)
    return ('<layer-list xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '  <item>\n' + "\n".join("    " + l for l in outer.strip().splitlines()) + '\n  </item>\n'
            '  <item android:left="2dp" android:top="2dp" android:right="2dp" android:bottom="2dp">\n'
            + "\n".join("    " + l for l in inner.strip().splitlines()) + '\n  </item>\n'
            '</layer-list>\n')


def oval_gradient(c1, c2, c3=None, stroke=None, sw=2):
    center = f' android:centerColor="{c3}"' if c3 else ""
    st = f'<stroke android:width="{sw}dp" android:color="{stroke}" />' if stroke else ''
    return ('<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">\n'
            f'  <gradient android:startColor="{c1}"{center} android:endColor="{c2}" android:angle="0" />\n'
            f'  {st}\n</shape>\n')


files = {
    "glass_panel": glass(30),
    "glass_card": glass(22),
    "glass_card_hi": glass(22),
    "glass_pill": glass(20, border=False),
    "glass_sheet": glass(34),
    "glass_hud": glass(28),
    "rgb_accent": shape(R, B, Y, 4, 0, G),
    "rgb_bar": shape(R, Y, G, 6, 0, B),
    "rgb_ring": oval_gradient(R, B, G, stroke="#FFFFFFFF", sw=2),
    "seek_track": shape("#FF3A404C", "#FF2A2F39", None, 6),
    "seek_fill": shape(R, B, G, 6, 0),
    "skeleton": shape("#FF232733", "#FF313746", None, 12),
    "skeleton_pill": shape("#FF232733", "#FF313746", None, 20),
    "btn_red": shape(R, "#FFC5221F", None, 24),
    "btn_blue": shape(B, "#FF1967D2", None, 24),
    "btn_green": shape(G, "#FF137333", None, 24),
    "btn_yellow": shape(Y, "#FFF29900", None, 24),
    "taskbar_bg": shape("#D917191F", "#D9121418", None, 22, 270, "#22FFFFFF", 1),
    "tile_bg": shape("#F2252933", "#F21B1E26", None, 24, 270, "#2AFFFFFF", 1),
    "tile_bg_focus": shape(R, B, G, 24, 0, "#FFFFFFFF", 2),
    "notif_card": glass(18, border=False),
    "scan_track": shape("#FF3A404C", "#FF2A2F39", None, 8),
}

outer = shape(R, G, B, 20, 0)
inner = shape(D1, D3, D2, 18, 270)
files["preview_bg"] = ('<layer-list xmlns:android="http://schemas.android.com/apk/res/android">\n'
                       '  <item>\n' + "\n".join("    " + l for l in outer.strip().splitlines()) + '\n  </item>\n'
                       '  <item android:left="2dp" android:top="2dp" android:right="2dp" android:bottom="2dp">\n'
                       + "\n".join("    " + l for l in inner.strip().splitlines()) + '\n  </item>\n'
                       '</layer-list>\n')

for name, content in files.items():
    with open(os.path.join(D, name + ".xml"), "w") as f:
        f.write(content)

print(f"wrote {len(files)} drawables to {D}")
