#!/usr/bin/env python3
"""Gera o ícone original do SubDroid (hexágono + "S" digital + trilhas de circuito, ciano sobre fundo escuro)
em todas as densidades mipmap (legado, redondo e primeiro plano do ícone adaptativo)."""
from PIL import Image, ImageDraw
import os

BG = (6, 16, 30, 255)
CY = (0, 229, 255, 255)
CY_DIM = (0, 229, 255, 110)
S = 1728  # supersample (108dp * 16)

def foreground():
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c = S / 2
    import math
    R = S * 0.27
    pts = [(c + R * math.cos(math.radians(60 * i - 90)), c + R * math.sin(math.radians(60 * i - 90))) for i in range(6)]
    w = int(S * 0.018)
    d.line(pts + [pts[0]], fill=CY, width=w, joint="curve")
    # trilhas de circuito saindo dos vértices
    for (x, y), ang in zip(pts, [-90, -30, 30, 90, 150, 210]):
        a = math.radians(ang)
        x2, y2 = x + math.cos(a) * S * 0.05, y + math.sin(a) * S * 0.05
        d.line([(x, y), (x2, y2)], fill=CY_DIM, width=w)
        r = S * 0.011
        d.ellipse([x2 - r, y2 - r, x2 + r, y2 + r], fill=CY)
    # "S" digital (7 segmentos: a, f, g, c, d)
    sx, sy, sw, sh, t = c - S * 0.085, c - S * 0.135, S * 0.17, S * 0.27, S * 0.034
    segs = [
        (sx, sy, sx + sw, sy + t),                         # topo
        (sx, sy, sx + t, sy + sh / 2),                      # alto-esq
        (sx, sy + sh / 2 - t / 2, sx + sw, sy + sh / 2 + t / 2),  # meio
        (sx + sw - t, sy + sh / 2, sx + sw, sy + sh),       # baixo-dir
        (sx, sy + sh - t, sx + sw, sy + sh),                # base
    ]
    for r in segs:
        d.rounded_rectangle(r, radius=t / 2, fill=CY)
    for nx, ny in [(sx + sw, sy + t / 2), (sx, sy + sh - t / 2)]:
        rr = S * 0.016
        d.ellipse([nx - rr, ny - rr, nx + rr, ny + rr], fill=(230, 252, 255, 255))
    return im

def legacy(fg, size, round_):
    big = Image.new("RGBA", (S, S), BG)
    big.alpha_composite(fg)
    mask = Image.new("L", (S, S), 0)
    m = ImageDraw.Draw(mask)
    if round_:
        m.ellipse([0, 0, S - 1, S - 1], fill=255)
    else:
        m.rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * 0.2), fill=255)
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    out.paste(big, (0, 0), mask)
    return out.resize((size, size), Image.LANCZOS)

root = os.path.join(os.path.dirname(__file__), "..")
res = os.path.join(root, "app/src/main/res")
fg = foreground()
for name, legacy_px, adaptive_px in [("mdpi", 48, 108), ("hdpi", 72, 162), ("xhdpi", 96, 216), ("xxhdpi", 144, 324), ("xxxhdpi", 192, 432)]:
    d = os.path.join(res, f"mipmap-{name}")
    os.makedirs(d, exist_ok=True)
    legacy(fg, legacy_px, False).save(os.path.join(d, "ic_launcher.png"))
    legacy(fg, legacy_px, True).save(os.path.join(d, "ic_launcher_round.png"))
    fg.resize((adaptive_px, adaptive_px), Image.LANCZOS).save(os.path.join(d, "ic_launcher_foreground.png"))
legacy(fg, 512, False).save(os.path.join(root, "icons/subdroid_icon_512.png"))
legacy(fg, 512, False).save(os.path.join(root, "assets/branding/subdroid_icon_512.png"))
print("ícones gerados")
