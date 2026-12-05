"""Cartes « Bingo <symbole> » (offertes par la carte Bingo de l'échoppe) et cartes des Jeux bonus
(grille, Roue, Plinko, Coup de poing : miniatures de l'écran Cinématique).
Le symbole vient du rouleau du jeu (assets/symbols), réduit à la grille de la carte."""
import os
import numpy as np
from PIL import Image, ImageDraw
from base import card, clip, corners, layer, INK, WHITE, hexc

SYMBOLS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'assets', 'symbols', '')
Y, YD, YL, R = hexc('#f2c14e'), hexc('#b0752a'), hexc('#fff1a8'), hexc('#d8333f')
STAR = ['..y..', '.yyy.', 'yyyyy', '.yyy.', 'y...y']

BINGO_SYMBOLS = {
    'double_bar': '1-double_bar', 'cherry': '2-cherry', 'seven': '3-seven', 'bar': '4-bar', 'grape': '5-grape',
    'bell': '6-bell', 'diamond': '7-diamond', 'triple_cherry': '8-triple_cherry', 'triple_seven': '9-triple_seven',
    'gold_bar': '10-gold_bar', 'watermelon': '11-watermelon', 'horseshoe': '13-horseshoe', 'ecu': '14-ecu',
    'sword': '15-sword', 'heart': '16-heart', 'die': '17-die', 'star': '18-star', 'bomb': '19-bomb',
    'crown': '20-crown', 'nugget': '21-nugget',
    # Nouveaux rouleaux (2026-11-01)
    'fangs': '22-fangs', 'piggy_bank': '23-piggy_bank', 'spiked_shield': '24-spiked_shield', 'scythe': '25-scythe',
    'moon': '26-moon', 'demon_king': '27-demon_king', 'luck_apostle': '28-luck_apostle', 'ticket': '29-ticket',
    'anchor': '30-anchor', 'gold_chip': '31-gold_chip', 'flame': '32-flame', 'descent': '33-descent',
    'bingo_light': '34-bingo_light',
    # Le Rapide de Minuit (2026-11-21)
    'steam': '35-steam',
    # Le Palace des Neiges (2026-11-21)
    'snowflake': '36-snowflake',
    # Le Temple du Destin (2026-11-21)
    'gong': '38-gong',
    # Le Manoir hanté (2026-11-21)
    'spectre': '37-spectre',
    # Paliers du mode sans fin (2026-12-02)
    'peak': '39-peak',
    'lightning': '40-lightning',
    'thunder': '41-thunder',
    'summit': '42-summit',
}


def symbol_sprite(name, max_w=24, max_h=21):
    """Le symbole du rouleau sans son fond, réduit en gardant sa palette (pas de flou)."""
    a = np.array(Image.open(SYMBOLS + name + '.png').convert('RGBA'))[::4, ::4].copy()   # grille 36x30
    bg = a[0, 0, :3].astype(int)
    a[(np.abs(a[:, :, :3].astype(int) - bg).sum(2) == 0)] = 0
    im = Image.fromarray(a)
    im = im.crop(im.getbbox())
    k = min(max_w / im.width, max_h / im.height, 1)
    w, h = max(1, round(im.width * k)), max(1, round(im.height * k))
    small = im.resize((w, h), Image.NEAREST)
    return small


def frame(pal, art):
    im = card(*pal)
    lay = layer()
    d = ImageDraw.Draw(lay)
    # enseigne lumineuse
    d.rectangle([11, 7, 27, 10], fill=INK)
    for i, x in enumerate(range(13, 27, 3)):
        d.rectangle([x, 8, x + 1, 9], fill=YL if i % 2 == 0 else Y)
    # fenêtre du rouleau
    d.rectangle([5, 13, 32, 40], fill=INK)
    d.rectangle([6, 14, 31, 39], fill=YD)
    d.rectangle([7, 15, 30, 38], fill=WHITE)
    art(lay, d)
    # trois voyants allumés : trois symboles pareils
    for x in (13, 18, 23):
        d.rectangle([x, 43, x + 2, 45], fill=INK)
        d.point((x + 1, 44), fill=R)
    clip(im, lay)
    corners(im, STAR, {'y': Y})
    return im


def bar_slab(d, y, h=7):
    """Barre BAR sans ses lettres (le texte ne survit pas à la réduction, et pas de texte sur les cartes)."""
    d.rectangle([8, y, 29, y + h - 1], fill=INK)
    d.rectangle([9, y + 1, 28, y + h - 2], fill=hexc('#2a2838'))
    d.line([(10, y + 1), (27, y + 1)], fill=hexc('#5a5870'))
    for x in range(11, 27, 4):
        d.rectangle([x, y + 3, x + 1, y + h - 3], fill=hexc('#f4ead8'))


def gold_ingot(d):
    d.polygon([(11, 22), (26, 22), (30, 33), (7, 33)], fill=INK)
    d.polygon([(12, 23), (25, 23), (28, 32), (9, 32)], fill=Y)
    d.polygon([(12, 23), (25, 23), (24, 26), (13, 26)], fill=YL)
    d.line([(9, 32), (28, 32)], fill=YD)


def bingo_card(sym):
    def draw(pal):
        def art(lay, d):
            if sym == '4-bar':
                return bar_slab(d, 24)
            if sym == '1-double_bar':
                bar_slab(d, 19)
                return bar_slab(d, 29)
            if sym == '10-gold_bar':
                return gold_ingot(d)
            sp = symbol_sprite(sym)
            lay.alpha_composite(sp, (19 - sp.width // 2, 27 - sp.height // 2))
        return frame(pal, art)
    return draw


def jeu_bonus(pal):
    def art(lay, d):
        cols = [hexc('#d8333f'), hexc('#3a6fd8'), hexc('#f4ead8'), hexc('#3fae4a'), hexc('#f2c14e')]
        for j in range(6):
            for i in range(6):
                x, y = 8 + i * 4, 16 + j * 4
                lit = i == j
                d.rectangle([x, y, x + 2, y + 2], fill=YL if lit else INK)
                d.point((x + 1, y + 1), fill=R if lit else cols[(i * 2 + j * 3) % 5])
    return frame(pal, art)


def jeu_bonus_roue(pal):
    def art(lay, d):
        cx, cy, r = 18, 27, 10
        d.ellipse([cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1], fill=INK)
        for i in range(8):
            d.pieslice([cx - r, cy - r, cx + r, cy + r], i * 45, i * 45 + 45, fill=R if i % 2 == 0 else hexc('#7a1424'))
        for i in range(8):
            a = np.radians(i * 45 + 22.5)
            d.point((round(cx + np.cos(a) * (r - 2)), round(cy + np.sin(a) * (r - 2))), fill=YL)
        d.rectangle([cx - 1, cy - 1, cx + 1, cy + 1], fill=Y)
        d.polygon([(cx - 3, 15), (cx + 3, 15), (cx, 19)], fill=INK)
        d.polygon([(cx - 2, 15), (cx + 2, 15), (cx, 18)], fill=YL)
    return frame(pal, art)


def jeu_bonus_plinko(pal):
    def art(lay, d):
        for row in range(5):
            for i in range(row + 2):
                x = 18 + round((i - (row + 1) / 2) * 4)
                d.point((x, 18 + row * 3), fill=INK)
        d.rectangle([19, 22, 21, 24], fill=INK)
        d.point((20, 23), fill=Y)
        cols = [R, hexc('#e8701d'), Y, hexc('#3fae4a'), hexc('#3a6fd8'), hexc('#3fae4a'), Y, hexc('#e8701d'), R]
        d.line([(7, 32), (30, 32)], fill=INK)
        for k, color in enumerate(cols):
            x = 8 + k * 2 + k // 2
            d.rectangle([x, 33, x + 1, 37], fill=color)
    return frame(pal, art)


def jeu_bonus_poing(pal):
    """La machine de coup de poing, de face : cloche, compteur, jauge, cible, et le gant qui frappe."""
    def art(lay, d):
        RD, OR, GR = hexc('#7a1424'), hexc('#e8701d'), hexc('#3fae4a')
        # la cloche en haut
        d.rectangle([16, 16, 20, 18], fill=INK)
        d.rectangle([17, 16, 19, 17], fill=Y)
        d.point((18, 15), fill=INK)
        # la colonne rouge, liserés dorés
        d.rectangle([13, 19, 23, 38], fill=INK)
        d.rectangle([14, 20, 22, 37], fill=R)
        d.line([(14, 20), (14, 37)], fill=Y)
        d.line([(22, 20), (22, 37)], fill=RD)
        # la jauge : allumée jusqu'en haut, du vert au rouge
        d.rectangle([16, 21, 20, 31], fill=INK)
        for k, color in enumerate((GR, GR, Y, Y, OR, R)):
            y = 30 - k * 2 + 1
            d.rectangle([17, y - 1, 19, y - 1], fill=color)
        d.rectangle([17, 22, 19, 22], fill=YL)
        # la cible ronde, au bas de la colonne
        d.ellipse([14, 32, 22, 38], fill=INK)
        d.ellipse([15, 33, 21, 37], fill=WHITE)
        d.ellipse([16, 34, 20, 36], fill=R)
        # le socle
        d.rectangle([10, 37, 26, 38], fill=INK)
        d.rectangle([11, 37, 25, 37], fill=YD)
        # le gant de boxe qui arrive par la droite
        d.ellipse([22, 29, 30, 36], fill=INK)
        d.ellipse([23, 30, 29, 35], fill=R)
        d.point((24, 31), fill=WHITE)
        d.line([(24, 34), (26, 32)], fill=RD)   # le pouce
        d.rectangle([27, 35, 30, 38], fill=INK)
        d.rectangle([28, 35, 29, 37], fill=WHITE)
        # l'impact : petites étoiles
        for x, y in ((11, 30), (12, 34), (24, 27)):
            d.point((x, y), fill=OR)
    return frame(pal, art)


DESIGNS = {'bingo_' + k: bingo_card(v) for k, v in BINGO_SYMBOLS.items()}
DESIGNS['jeu_bonus'] = jeu_bonus
DESIGNS['jeu_bonus_roue'] = jeu_bonus_roue
DESIGNS['jeu_bonus_plinko'] = jeu_bonus_plinko
DESIGNS['jeu_bonus_poing'] = jeu_bonus_poing
