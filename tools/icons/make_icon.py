"""Fabrique l'icône de Lucky Conquest (fenêtre, Windows, macOS, Steam) à partir des symboles du jeu.

Un 7 rouge couronné sur le tapis vert, dans un cadre doré. Tout est assemblé en pixel art
(agrandissements au plus proche voisin, sans lissage).

    python3 tools/icons/make_icon.py

Écrit :
  lwjgl3/src/main/resources/window_icon16.png ... window_icon128.png   (icône de la fenêtre)
  lwjgl3/icons/logo.png (256), logo.ico, logo.icns         (exécutables construo)
  lwjgl3/icons/logo_1024.png                               (source pour Steam : icône, communauté)
"""
from collections import deque
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SYMBOLS = ROOT / "assets" / "symbols"

FELT = (30, 110, 60, 255)
FELT_DARK = (20, 80, 44, 255)
GOLD = (245, 190, 50, 255)
GOLD_DARK = (170, 110, 20, 255)
OUTLINE = (30, 18, 10, 255)


def cut_background(path):
    """Symbole sans son fond clair : remplissage depuis les bords, puis recadrage."""
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    px = img.load()
    bg = px[0, 0]
    seen = set()
    todo = deque((x, y) for x in range(w) for y in (0, h - 1))
    todo.extend((x, y) for y in range(h) for x in (0, w - 1))
    while todo:
        x, y = todo.popleft()
        if (x, y) in seen or not (0 <= x < w and 0 <= y < h):
            continue
        seen.add((x, y))
        if sum(abs(a - b) for a, b in zip(px[x, y][:3], bg[:3])) > 30:
            continue
        px[x, y] = (0, 0, 0, 0)
        todo.extend(((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
    return img.crop(img.getbbox())


def rounded_square(size, radius, color):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    for y in range(size):
        for x in range(size):
            dx = max(radius - x, x - (size - 1 - radius), 0)
            dy = max(radius - y, y - (size - 1 - radius), 0)
            if dx * dx + dy * dy <= radius * radius:
                px[x, y] = color
    return img


def base_icon():
    """Icône de base en 64 x 64 pixels « logiques »."""
    n = 64
    icon = rounded_square(n, 12, OUTLINE)
    icon.alpha_composite(rounded_square(n - 2, 11, GOLD_DARK), (1, 1))
    icon.alpha_composite(rounded_square(n - 4, 10, GOLD), (2, 2))
    icon.alpha_composite(rounded_square(n - 8, 8, FELT_DARK), (4, 4))
    icon.alpha_composite(rounded_square(n - 10, 7, FELT), (5, 5))

    seven = cut_background(SYMBOLS / "3-seven.png")
    crown = cut_background(SYMBOLS / "20-crown.png")
    # Les symboles sont dessinés à l'échelle 6 (pixels de 6 x 6) : on revient à leur trame.
    seven = seven.resize((max(1, seven.width // 6 * 2), max(1, seven.height // 6 * 2)), Image.NEAREST)
    crown = crown.resize((max(1, crown.width // 6), max(1, crown.height // 6)), Image.NEAREST)
    sx = (n - seven.width) // 2
    sy = n - 8 - seven.height
    icon.alpha_composite(seven, (sx + 1, sy))
    icon.alpha_composite(crown, ((n - crown.width) // 2 - 1, max(6, sy - crown.height + 1)))
    return icon


def main():
    base = base_icon()
    res = ROOT / "lwjgl3" / "src" / "main" / "resources"
    icons = ROOT / "lwjgl3" / "icons"
    for size in (16, 32, 64, 128):
        scaled = base.resize((size, size), Image.NEAREST if size >= 64 else Image.BOX)
        scaled.save(res / f"window_icon{size}.png")
    big = base.resize((1024, 1024), Image.NEAREST)
    big.save(icons / "logo_1024.png")
    base.resize((256, 256), Image.NEAREST).save(icons / "logo.png")
    big.save(icons / "logo.ico", sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    big.save(icons / "logo.icns")


if __name__ == "__main__":
    main()
