# -*- coding: utf-8 -*-
"""Generate line icons for the mini program tab bar and menus."""
import os
from PIL import Image, ImageDraw

SIZE = 384  # draw at 4x of 96
OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "miniapp", "assets", "icons")
os.makedirs(OUT, exist_ok=True)

GRAY = (138, 143, 153, 255)
ACTIVE = (255, 90, 60, 255)
INK = (43, 47, 58, 255)


def canvas():
    return Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))


def save(img, name):
    img.resize((96, 96), Image.LANCZOS).save(os.path.join(OUT, name + ".png"), optimize=True)


def line(d, pts, color, w=24):
    d.line(pts, fill=color, width=w, joint="curve")
    for p in (pts[0], pts[-1]):
        r = w / 2
        d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=color)


def poly(d, pts, color, w=20):
    d.line(list(pts) + [pts[0]], fill=color, width=w, joint="curve")


def home(d, c):
    line(d, [(70, 186), (192, 82), (314, 186)], c)
    d.rounded_rectangle([104, 178, 280, 312], radius=22, outline=c, width=22)
    d.rounded_rectangle([164, 240, 220, 312], radius=10, outline=c, width=18)


def category(d, c):
    for box in [(80, 80, 178, 178), (206, 80, 304, 178), (80, 206, 178, 304), (206, 206, 304, 304)]:
        d.rounded_rectangle(box, radius=26, outline=c, width=22)


def cart(d, c):
    line(d, [(74, 90), (118, 90), (146, 150)], c, 20)
    poly(d, [(146, 150), (330, 150), (302, 262), (174, 262)], c, 20)
    d.ellipse([176, 286, 216, 326], fill=c)
    d.ellipse([270, 286, 310, 326], fill=c)


def user(d, c):
    d.ellipse([146, 78, 238, 170], outline=c, width=22)
    d.arc([92, 208, 292, 408], start=180, end=360, fill=c, width=22)


def wallet(d, c):
    d.rounded_rectangle([68, 104, 316, 286], radius=28, outline=c, width=22)
    d.line([(68, 160), (316, 160)], fill=c, width=20)
    d.ellipse([258, 208, 290, 240], fill=c)


def box(d, c):
    d.rounded_rectangle([92, 152, 292, 306], radius=18, outline=c, width=20)
    poly(d, [(92, 152), (150, 94), (346, 94), (292, 152)], c, 18)
    poly(d, [(292, 152), (346, 94), (346, 248), (292, 306)], c, 18)


def truck(d, c):
    d.rounded_rectangle([60, 146, 230, 274], radius=16, outline=c, width=20)
    poly(d, [(230, 190), (312, 190), (344, 240), (344, 274), (230, 274)], c, 20)
    d.ellipse([120, 272, 168, 320], outline=c, width=18)
    d.ellipse([272, 272, 320, 320], outline=c, width=18)


def check(d, c):
    d.ellipse([70, 70, 314, 314], outline=c, width=22)
    line(d, [(130, 196), (180, 246), (262, 146)], c, 24)


def pin(d, c):
    d.ellipse([128, 70, 256, 198], outline=c, width=22)
    line(d, [(146, 178), (192, 314)], c, 22)
    line(d, [(238, 178), (192, 314)], c, 22)
    d.ellipse([172, 114, 212, 154], fill=c)


def headset(d, c):
    d.arc([78, 76, 306, 304], start=180, end=360, fill=c, width=24)
    d.rounded_rectangle([66, 196, 122, 300], radius=24, outline=c, width=20)
    d.rounded_rectangle([262, 196, 318, 300], radius=24, outline=c, width=20)


def info(d, c):
    d.ellipse([70, 70, 314, 314], outline=c, width=22)
    d.ellipse([178, 118, 206, 146], fill=c)
    d.line([(192, 178), (192, 268)], fill=c, width=22)


def search(d, c):
    d.ellipse([96, 84, 262, 250], outline=c, width=24)
    line(d, [(246, 234), (312, 300)], c, 26)


def arrow(d, c):
    line(d, [(142, 112), (230, 192), (142, 272)], c, 22)


ICONS = {
    "tab-home": home, "tab-category": category, "tab-cart": cart, "tab-user": user,
    "ico-wallet": wallet, "ico-box": box, "ico-truck": truck, "ico-check": check,
    "ico-pin": pin, "ico-headset": headset, "ico-info": info, "ico-search": search,
    "ico-arrow": arrow,
}

for name, fn in ICONS.items():
    if name.startswith("tab-"):
        img = canvas()
        fn(ImageDraw.Draw(img), GRAY)
        save(img, name)
        img = canvas()
        fn(ImageDraw.Draw(img), ACTIVE)
        save(img, name + "-active")
    elif name in ("ico-search",):
        img = canvas()
        fn(ImageDraw.Draw(img), (255, 255, 255, 255))
        save(img, name)
    else:
        img = canvas()
        fn(ImageDraw.Draw(img), INK)
        save(img, name)

print("icons ->", OUT)