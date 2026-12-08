# -*- coding: utf-8 -*-
"""Generate consistent product/banner artwork for the mall demo."""
import os
from PIL import Image, ImageDraw, ImageFilter

S = 2048  # supersampled canvas
OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "assets_gen")
PROD_DIR = os.path.join(OUT, "products")
BAN_DIR = os.path.join(OUT, "banners")
os.makedirs(PROD_DIR, exist_ok=True)
os.makedirs(BAN_DIR, exist_ok=True)

INK = (43, 47, 58, 255)
WHITE = (255, 255, 255, 255)


def hex2rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def gradient(size, c1, c2, horizontal=False):
    w, h = size
    base = Image.new("RGB", (w, h))
    px = base.load()
    r1, g1, b1 = c1
    r2, g2, b2 = c2
    steps = w if horizontal else h
    for i in range(steps):
        t = i / max(steps - 1, 1)
        col = (int(r1 + (r2 - r1) * t), int(g1 + (g2 - g1) * t), int(b1 + (b2 - b1) * t))
        if horizontal:
            for y in range(h):
                px[i, y] = col
        else:
            for x in range(w):
                px[x, i] = col
    return base


def shape_layer():
    return Image.new("RGBA", (S, S), (0, 0, 0, 0))


def rgba(c, a=255):
    c = hex2rgb(c) if isinstance(c, str) else c[:3]
    return (c[0], c[1], c[2], a)


def line(d, p1, p2, fill, w):
    d.line([p1, p2], fill=fill, width=w)
    for p in (p1, p2):
        r = w / 2
        d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=fill)


def rr(d, box, r, fill=None, outline=None, w=0):
    d.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=w)


def ellipse(d, box, fill=None, outline=None, w=0):
    d.ellipse(box, fill=fill, outline=outline, width=w)


# ---------------- product icons ----------------
def ic_headphones(d, ink, acc, acc2):
    d.arc([620, 470, 1428, 1290], start=180, end=360, fill=ink, width=96)
    rr(d, [556, 900, 764, 1348], 104, fill=ink)
    rr(d, [1284, 900, 1492, 1348], 104, fill=ink)
    rr(d, [604, 962, 716, 1286], 56, fill=acc)
    rr(d, [1332, 962, 1444, 1286], 56, fill=acc2)
    ellipse(d, [1356, 1040, 1420, 1104], fill=ink)


def ic_watch(d, ink, acc, acc2):
    rr(d, [846, 330, 1202, 700], 70, fill=ink)
    rr(d, [846, 1348, 1202, 1718], 70, fill=ink)
    rr(d, [744, 620, 1304, 1428], 190, fill=ink)
    rr(d, [784, 686, 1264, 1362], 150, fill=acc)
    ellipse(d, [900, 900, 1148, 1148], outline=ink, w=14)
    line(d, (1024, 1024), (1024, 918), ink, 16)
    line(d, (1024, 1024), (1104, 1074), ink, 16)
    ellipse(d, [1180, 726, 1220, 766], fill=acc2)


def ic_coffee(d, ink, acc, acc2):
    d.polygon([(812, 552), (1236, 552), (1166, 906), (882, 906)], fill=ink)
    rr(d, [742, 906, 1258, 1576], 130, fill=acc)
    rr(d, [742, 1240, 1258, 1576], 130, fill=acc2)
    rr(d, [742, 1240, 1258, 1300], 0, fill=acc2)
    d.arc([1200, 1000, 1452, 1330], start=270, end=90, fill=ink, width=58)
    for i, x in enumerate((930, 1024, 1118)):
        d.arc([x - 60, 300 + i * 20, x + 60, 440 + i * 20], start=90, end=270, fill=ink, width=18)


def ic_backpack(d, ink, acc, acc2):
    rr(d, [780, 470, 896, 700], 58, fill=ink)
    rr(d, [1152, 470, 1268, 700], 58, fill=ink)
    rr(d, [700, 640, 1348, 1604], 230, fill=ink)
    rr(d, [700, 640, 1348, 986], 230, fill=acc)
    rr(d, [760, 986, 1288, 1080], 40, fill=acc2)
    rr(d, [868, 1120, 1180, 1424], 90, fill=acc2)
    rr(d, [992, 1180, 1056, 1250], 22, fill=ink)


def ic_diffuser(d, ink, acc, acc2):
    rr(d, [700, 980, 1348, 1560], 170, fill=ink)
    rr(d, [780, 840, 1268, 1120], 130, fill=acc)
    ellipse(d, [968, 940, 1080, 1010], fill=WHITE)
    for i, (x, y, r) in enumerate(((900, 700, 90), (1080, 640, 70), (1200, 760, 50))):
        d.arc([x - r, y - r, x + r, y + r], start=200, end=520, fill=acc2, width=16)
    ellipse(d, [980, 1360, 1068, 1448], outline=WHITE, w=12)


def ic_keyboard(d, ink, acc, acc2):
    rr(d, [540, 840, 1508, 1400], 110, fill=ink)
    rr(d, [584, 884, 1464, 1356], 80, fill=acc2)
    kw, gap = 118, 34
    x0, y0 = 640, 930
    for r in range(3):
        for c in range(8):
            rr(d, [x0 + c * (kw + gap), y0 + r * (110), x0 + c * (kw + gap) + kw, y0 + r * 110 + 84], 20, fill=WHITE)
    rr(d, [832, 1240, 1216, 1324], 26, fill=WHITE)
    rr(d, [640, 1240, 800, 1324], 26, fill=acc)
    rr(d, [1248, 1240, 1408, 1324], 26, fill=acc)


def ic_bottle(d, ink, acc, acc2):
    d.arc([880, 420, 1168, 640], start=200, end=340, fill=acc2, width=34)
    rr(d, [884, 560, 1164, 720], 54, fill=acc)
    rr(d, [812, 700, 1236, 1608], 200, fill=ink)
    rr(d, [856, 800, 918, 1500], 28, fill=acc2)
    rr(d, [930, 760, 1200, 880], 0, fill=ink)


def ic_speaker(d, ink, acc, acc2):
    rr(d, [640, 740, 1408, 1470], 130, fill=ink)
    for r in (300, 210, 120):
        ellipse(d, [1024 - r, 1104 - r, 1024 + r, 1104 + r], outline=acc2, w=18)
    ellipse(d, [1000, 1080, 1048, 1128], fill=acc2)
    ellipse(d, [1284, 812, 1332, 860], fill=acc)
    rr(d, [700, 1540, 1348, 1600], 30, fill=ink)


def ic_cleanser(d, ink, acc, acc2):
    rr(d, [806, 900, 1246, 1630], 150, fill=acc, outline=ink, w=18)
    rr(d, [942, 780, 1110, 926], 22, fill=ink)
    rr(d, [942, 716, 1252, 802], 38, fill=ink)
    rr(d, [930, 1040, 1122, 1420], 40, fill=WHITE)
    for (x, y, r) in ((1220, 900, 46), (1320, 780, 30), (1150, 700, 22)):
        ellipse(d, [x - r, y - r, x + r, y + r], outline=acc2, w=8)


ICONS = {
    "p1": (ic_headphones, "#e9edf5", "#dfe6f2", "#6d7b96", "#b8c3d9"),
    "p2": (ic_watch, "#efeaf8", "#e0d7f2", "#7c6ba8", "#c9bce8"),
    "p3": (ic_coffee, "#f6efe4", "#e9d7bf", "#8a6a48", "#c9a47a"),
    "p4": (ic_backpack, "#edf2ea", "#dbe7da", "#5f7a63", "#a9c2ad"),
    "p5": (ic_diffuser, "#f9edef", "#f2dbe0", "#a06777", "#e0b7c1"),
    "p6": (ic_keyboard, "#f3efe7", "#e6ddcd", "#7a6f58", "#cabfa4"),
    "p7": (ic_bottle, "#e9f2f5", "#d6e6ec", "#56808c", "#a3c5cf"),
    "p8": (ic_speaker, "#f6ede4", "#ebd6c3", "#8a6242", "#cfae8c"),
    "p9": (ic_cleanser, "#edf6f1", "#dbeee4", "#4f7c67", "#a2cdb7"),
}


def gen_product(key):
    fn, c1, c2, acc, acc2 = ICONS[key]
    img = gradient((S, S), hex2rgb(c1), hex2rgb(c2)).convert("RGBA")
    deco = shape_layer()
    dd = ImageDraw.Draw(deco)
    ellipse(dd, [260, 200, 1800, 1740], fill=(255, 255, 255, 90))
    ellipse(dd, [1450, 150, 1750, 450], fill=rgba(acc, 36))
    ellipse(dd, [330, 1500, 470, 1640], fill=rgba(acc2, 46))
    img = Image.alpha_composite(img, deco)
    layer = shape_layer()
    d = ImageDraw.Draw(layer)
    fn(d, rgba(INK), rgba(acc), rgba(acc2))
    shadow = shape_layer()
    ds = ImageDraw.Draw(shadow)
    ellipse(ds, [620, 1590, 1430, 1700], fill=(30, 34, 46, 60))
    shadow = shadow.filter(ImageFilter.GaussianBlur(40))
    img = Image.alpha_composite(img, shadow)
    img = Image.alpha_composite(img, layer)
    img = img.convert("RGB").resize((1000, 1000), Image.LANCZOS)
    img.save(os.path.join(PROD_DIR, key + ".jpg"), quality=88, optimize=True)
    print("product", key, "ok")


# ---------------- banners ----------------
BANNERS = {
    "b1": ((26, 30, 58), (74, 48, 112), "p1", (196, 170, 255)),
    "b2": ((94, 62, 40), (176, 118, 74), "p3", (255, 214, 170)),
    "b3": ((24, 62, 60), (56, 112, 96), "p4", (170, 226, 205)),
}


def gen_banner(key, c1, c2, icon_key, tint):
    W, H = 2112, 968
    fn, _, _, _, _ = ICONS[icon_key]
    img = gradient((W, H), c1, c2).convert("RGBA")
    deco = shape_layer().resize((W, H))
    dd = ImageDraw.Draw(deco)
    dd.ellipse([W - 820, -380, W + 380, 820], fill=(255, 255, 255, 18))
    dd.ellipse([W - 620, 220, W + 160, 1000], fill=(255, 255, 255, 14))
    dd.ellipse([-260, H - 260, 240, H + 240], fill=(255, 255, 255, 10))
    img = Image.alpha_composite(img, deco)
    icon = shape_layer()
    di = ImageDraw.Draw(icon)
    fn(di, (255, 255, 255, 240), rgba(tint, 255), (255, 255, 255, 130))
    icon = icon.resize((820, 820), Image.LANCZOS)
    pos = (W - 900, (H - 820) // 2 + 30)
    img.alpha_composite(icon, pos)
    # smooth bottom vignette for text legibility
    grad = Image.linear_gradient("L").rotate(180).resize((W, H), Image.LANCZOS)
    alpha = grad.point(lambda v: int(((v / 255.0) ** 1.6) * 110))
    shade = Image.new("RGBA", (W, H), (8, 10, 18, 255))
    shade.putalpha(alpha)
    img = Image.alpha_composite(img, shade)
    out = img.convert("RGB").resize((1400, 640), Image.LANCZOS)
    out.save(os.path.join(BAN_DIR, key + ".jpg"), quality=88, optimize=True)
    print("banner", key, "ok")


if __name__ == "__main__":
    for k in ICONS:
        gen_product(k)
    for k, (c1, c2, ik) in BANNERS.items():
        gen_banner(k, c1, c2, ik)
    print("done ->", OUT)