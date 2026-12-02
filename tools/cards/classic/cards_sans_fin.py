"""Cartes des paliers du mode sans fin (2026-12-02) : une carte, bien plus forte que celles de la boutique,
gagnée une seule fois au premier passage de certains paliers (étages 5, 15, 20, 30, 35, 45). Style des cartes
classiques (voir base.py et README.md) : pixel art, contour encre, aucun texte ni chiffre. L'index d'angle est un
petit pic enneigé, le même pour les six cartes (ce sont les cartes du sommet). En couleurs : la famille 'sommet'."""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from base import *  # noqa: E402,F401

Y, YD, YL = hexc('#f2c14e'), hexc('#b0752a'), hexc('#fff1a8')
ST, STD, STL = hexc('#9aa6b4'), hexc('#5e6878'), hexc('#d4dce4')
R, RD, RL = hexc('#d8333f'), hexc('#8e1420'), hexc('#ff8a8a')
G, GD, GL = hexc('#3fae4a'), hexc('#23793a'), hexc('#8ef05a')
B, BD, BL = hexc('#3a6fd8'), hexc('#24459a'), hexc('#8ab0f0')
P, PD, PL = hexc('#8a4fc8'), hexc('#552a88'), hexc('#c8a0f0')
SK, SKD = hexc('#f0c8a0'), hexc('#c09070')
CY, CYD = hexc('#58d0e0'), hexc('#2a8a9c')
SNOW = hexc('#f8fbff')

PEAK = ['..s..', '.sws.', 'sssss']


def poly(d, pts, col):
    d.polygon([(round(x), round(y)) for x, y in pts], fill=col)


def part(L, shape, detail=None):
    """Dessine `shape(d)` sur un calque, le cerne d'encre, puis ajoute `detail(d)` par-dessus."""
    S = layer()
    shape(ImageDraw.Draw(S))
    S = outline(S)
    if detail:
        detail(ImageDraw.Draw(S))
    L.alpha_composite(S)


def sparkle(d, x, y, col=YL):
    d.point([(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)], fill=col)
    d.point((x, y), fill=WHITE)


def finish(im, L):
    clip(im, L)
    corners(im, PEAK, {'s': STD, 'w': SNOW})
    return im


def mountain(L, x0, x1, base, top, snow=True):
    """Une montagne grise de `x0` à `x1` posée sur `base`, son sommet à `top`, la neige en haut."""
    cx = (x0 + x1) / 2
    def shape(d):
        poly(d, [(x0, base), (cx, top), (x1, base)], ST)
    def detail(d):
        if snow:
            h = (base - top) * 0.3
            w = (x1 - x0) / 2 * 0.3
            poly(d, [(cx - w, top + h), (cx, top), (cx + w, top + h), (cx + w / 3, top + h - 1),
                     (cx - w / 3, top + h + 1)], SNOW)
        d.line([(cx + 1, top + 2), (x1 - 2, base - 1)], fill=STD)
    part(L, shape, detail)


def air_des_cimes(pal):
    """Air des cimes : une épée d'argent qui fend le vent au-dessus d'un pic enneigé (coup fort et perçant)."""
    im = card(*pal)
    L = layer()
    mountain(L, 5, 33, 47, 30)
    d = ImageDraw.Draw(L)
    for y, x0, x1 in ((14, 6, 15), (19, 21, 31), (25, 8, 17)):  # rafales de vent
        d.line([(x0, y), (x1, y)], fill=WHITE)
        d.point((x1 + 1, y - 1), fill=WHITE)
    def sword(d):
        poly(d, [(9, 33), (27, 9), (30, 8), (29, 11), (11, 35)], STL)
        poly(d, [(8, 29), (15, 36), (13, 38), (6, 31)], Y)
        poly(d, [(9, 35), (10, 36), (6, 41), (5, 40)], hexc('#a0643a'))
    part(L, sword, lambda d: d.line([(11, 33), (28, 10)], fill=ST))
    sparkle(ImageDraw.Draw(L), 30, 6)
    return finish(im, L)


def second_souffle(pal):
    """Second souffle : un coeur rouge porté par deux ailes blanches, un souffle vert qui l'entoure (soin)."""
    im = card(*pal)
    L = layer()
    def wings(d):
        for side in (-1, 1):
            cx = 19 + side * 6
            poly(d, [(cx, 22), (cx + side * 12, 14), (cx + side * 13, 20), (cx + side * 11, 26), (cx + side * 4, 30)],
                 WHITE)
    part(L, wings, lambda d: [d.line([(19 + s * 9, 20), (19 + s * 15, 17)], fill=STL) for s in (-1, 1)])
    def heart(d):
        d.ellipse([11, 16, 20, 25], fill=R)
        d.ellipse([18, 16, 27, 25], fill=R)
        poly(d, [(11, 22), (27, 22), (19, 33)], R)
    part(L, heart, lambda d: (d.point([(14, 18), (13, 19)], fill=RL), d.line([(20, 30), (25, 23)], fill=RD)))
    d = ImageDraw.Draw(L)
    for k in range(18):  # le souffle : une spirale verte autour du coeur
        a = math.radians(k * 24)
        r = 10 + k * 0.45
        d.point((round(19 + r * math.cos(a)), round(36 + r * 0.35 * math.sin(a))), fill=GL if k % 2 else G)
    sparkle(d, 8, 10)
    sparkle(d, 30, 40)
    return finish(im, L)


def main_du_destin(pal):
    """Main du destin : une main d'or qui tient un éventail de quatre cartes (plus de cartes jouées et piochées)."""
    im = card(*pal)
    L = layer()
    cx, cy, w, h = 19, 36, 5, 22
    for k, col in enumerate((B, G, R, P)):
        a = math.radians(-39 + k * 26)
        def rot(px, py, a=a):
            return (cx + px * math.cos(a) - py * math.sin(a), cy + px * math.sin(a) + py * math.cos(a))
        def shape(d, rot=rot):
            poly(d, [rot(-w, -h), rot(w, -h), rot(w, 0), rot(-w, 0)], WHITE)
        def detail(d, rot=rot, col=col):
            x, y = rot(0, -h + 6)
            poly(d, [(x, y - 2), (x + 2, y), (x, y + 2), (x - 2, y)], col)
        part(L, shape, detail)
    def hand(d):
        d.ellipse([13, 34, 25, 44], fill=Y)
        d.rectangle([15, 41, 23, 48], fill=Y)
        d.ellipse([9, 33, 15, 39], fill=Y)  # le pouce
    part(L, hand, lambda d: (d.line([(15, 39), (23, 39)], fill=YD), d.point((11, 35), fill=YL)))
    d = ImageDraw.Draw(L)
    sparkle(d, 6, 8)
    sparkle(d, 31, 44)
    return finish(im, L)


def mirage_absolu(pal):
    """Mirage absolu : une cerise vue trois fois, deux mirages pâles qui tremblent (symboles comptés trois fois)."""
    im = card(*pal)
    L = layer()
    def cherry(cx, cy, col, light, dark):
        def shape(d):
            d.ellipse([cx - 4, cy, cx + 1, cy + 5], fill=col)
            d.ellipse([cx + 1, cy + 1, cx + 6, cy + 6], fill=col)
        def detail(d):
            d.point([(cx - 3, cy + 1), (cx + 2, cy + 2)], fill=light)
            d.line([(cx - 2, cy), (cx + 2, cy - 7)], fill=dark)
            d.line([(cx + 3, cy + 1), (cx + 2, cy - 7)], fill=dark)
            d.line([(cx + 2, cy - 7), (cx + 5, cy - 8)], fill=G)
        part(L, shape, detail)
    cherry(9, 15, PL, WHITE, PD)
    cherry(26, 15, PL, WHITE, PD)
    cherry(17, 28, R, RL, GD)
    d = ImageDraw.Draw(L)
    for y in (42, 45):  # la chaleur du mirage : des lignes qui ondulent
        for x in range(6, 32):
            d.point((x, y + round(math.sin(x * 0.8 + y))), fill=CY if x % 3 else CYD)
    sparkle(d, 31, 30)
    sparkle(d, 7, 32)
    return finish(im, L)


def dernier_mot(pal):
    """Dernier mot : un bouclier d'or qui arrête un coup (l'épée brisée tombe), un coeur au centre (soin)."""
    im = card(*pal)
    L = layer()
    def shield(d):
        poly(d, [(8, 12), (30, 12), (30, 26), (19, 41), (8, 26)], Y)
    def shield_detail(d):
        poly(d, [(11, 15), (27, 15), (27, 25), (19, 37), (11, 25)], B)
        d.ellipse([14, 19, 19, 24], fill=R)
        d.ellipse([18, 19, 23, 24], fill=R)
        poly(d, [(14, 22), (23, 22), (19, 28)], R)
        d.point((15, 20), fill=RL)
        d.line([(9, 13), (29, 13)], fill=YL)
    part(L, shield, shield_detail)
    def broken(d):  # l'épée brisée qui rebondit
        poly(d, [(28, 33), (33, 29), (34, 30), (29, 35)], STL)
        poly(d, [(6, 41), (10, 37), (11, 38), (7, 42)], STL)
    part(L, broken)
    d = ImageDraw.Draw(L)
    for x, y in ((6, 8), (32, 8), (19, 6)):
        sparkle(d, x, y)
    for k in range(3):  # l'onde du choc
        d.arc([4 - k * 2, 44 - k, 34 + k * 2, 50 + k], 200, 340, fill=WHITE)
    return finish(im, L)


def echo_eternel(pal):
    """Écho éternel : une carte jouée, suivie de deux échos d'elle-même de plus en plus pâles (rejouée deux fois)."""
    im = card(*pal)
    L = layer()
    for k, (dx, face, mark) in enumerate(((16, hexc('#e6ecf6'), PL), (11, hexc('#f2f5fa'), P), (6, WHITE, R))):
        def shape(d, dx=dx, face=face):
            d.rectangle([dx, 12 + k * 3, dx + 14, 33 + k * 3], fill=face)
        def detail(d, dx=dx, mark=mark):
            cx, cy = dx + 7, 22 + k * 3
            poly(d, [(cx, cy - 4), (cx + 3, cy), (cx, cy + 4), (cx - 3, cy)], mark)
        part(L, shape, detail)
    d = ImageDraw.Draw(L)
    for r in (5, 8, 11):  # les ondes de l'écho
        d.arc([19 - r * 1.4, 42 - r * 0.5, 19 + r * 1.4, 42 + r * 0.5], 0, 180, fill=CY)
    sparkle(d, 31, 9)
    sparkle(d, 30, 40)
    return finish(im, L)


DESIGNS = {
    'air_des_cimes': air_des_cimes,
    'second_souffle': second_souffle,
    'main_du_destin': main_du_destin,
    'mirage_absolu': mirage_absolu,
    'dernier_mot': dernier_mot,
    'echo_eternel': echo_eternel,
}
