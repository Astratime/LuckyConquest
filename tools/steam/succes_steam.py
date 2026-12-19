"""Prépare les succès Steam à partir des succès du jeu.

    python3 tools/steam/succes_steam.py [dossier_de_sortie]

Écrit dans le dossier (par défaut build/steam-succes, hors du dépôt) :
  succes.csv        nom d'API, noms et descriptions FR et EN (à recopier dans Steamworks)
  icons/<API>.png         icône du succès atteint (256 x 256)
  icons/<API>_gris.png    icône du succès pas encore atteint (même image en gris)

Le nom d'API Steam est le nom de l'énumération Achievement (ex : FIRST_WIN) : c'est ce
que le jeu envoie à Steam (voir lwjgl3/.../SteamStore.java). Les icônes reprennent un
symbole du jeu par famille de succès, sur le tapis vert et dans le cadre doré de l'icône du jeu.
"""
import csv
import json
import re
import sys
from collections import deque
from pathlib import Path

from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "core" / "src" / "main" / "java" / "fr" / "astratime" / "lucky"

# Couleurs de l'icône du jeu (tools/icons/py).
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

# Symbole du jeu affiché pour chaque famille (commentaire « // Famille » dans Achievement.java).
FAMILY_SYMBOL = {
    "Combats": "15-sword.png",
    "Exploration": "21-nugget.png",
    "Exploration difficile": "32-flame.png",
    "Histoire": "18-star.png",
    "Progression": "20-crown.png",
    "Bestiaire": "22-fangs.png",
    "Ennemis dorés": "31-gold_chip.png",
    "Nouveau contenu": "12-joker.png",
}


def chapter_numbers():
    text = (JAVA / "entities" / "tower" / "Chapter.java").read_text(encoding="utf-8")
    names = re.findall(r"^    ([A-Z_]+)\(", text, re.M)
    return {name: i + 1 for i, name in enumerate(names)}, len(names)


def notebook_size():
    text = (JAVA / "progress" / "Notebook.java").read_text(encoding="utf-8")
    return len(re.findall(r"^\s*page\(EnemyKind\.", text, re.M))


def achievements():
    text = (JAVA / "progress" / "Achievement.java").read_text(encoding="utf-8")
    body = text[text.index("public enum Achievement"):]
    family = "Combats"
    rows = []
    for line in body.splitlines():
        comment = re.match(r"\s*// ([^(:]+)", line)
        if comment:
            family = comment.group(1).strip()
            continue
        m = re.match(r'\s*([A-Z0-9_]+)\("((?:[^"\\]|\\.)*)",\s*"((?:[^"\\]|\\.)*)"', line)
        if m:
            api = m.group(1)
            # Fortune faite est rangé après les succès difficiles, mais c'est un succès d'Exploration normale.
            rows.append((api, m.group(2), m.group(3), "Exploration" if api == "FORTUNE" else family))
        if line.strip().endswith(";") and rows:
            break
    return rows


def english():
    table = {}
    for f in sorted((ROOT / "assets" / "i18n" / "en").glob("*.json")):
        table.update(json.loads(f.read_text(encoding="utf-8")))
    return table


def family_of(name):
    return name if name in FAMILY_SYMBOL else "Combats"


def icon(symbol_file, size=256):
    base = rounded_square(64, 12, OUTLINE)
    base.alpha_composite(rounded_square(62, 11, GOLD_DARK), (1, 1))
    base.alpha_composite(rounded_square(60, 10, GOLD), (2, 2))
    base.alpha_composite(rounded_square(56, 8, FELT_DARK), (4, 4))
    base.alpha_composite(rounded_square(54, 7, FELT), (5, 5))
    symbol = cut_background(ROOT / "assets" / "symbols" / symbol_file)
    symbol = symbol.resize((max(1, symbol.width // 6 * 2), max(1, symbol.height // 6 * 2)), Image.NEAREST)
    base.alpha_composite(symbol, ((64 - symbol.width) // 2, (64 - symbol.height) // 2))
    return base.resize((size, size), Image.NEAREST)


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "build" / "steam-succes"
    (out / "icons").mkdir(parents=True, exist_ok=True)
    chapters, chapter_count = chapter_numbers()
    args = {
        "COMET": chapters["GENESE"], "HALFWAY": chapters["ECLATS_DISPERSES"],
        "ORIGIN": chapter_count, "HARD_TOWER": chapter_count, "FULL_NOTEBOOK": notebook_size(),
    }
    en = english()
    cache = {}
    with open(out / "succes.csv", "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["api", "nom_fr", "description_fr", "name_en", "description_en", "famille"])
        for api, name, desc, family in achievements():
            name_en = en.get(name, name)
            desc_en = en.get(desc, desc)
            if api in args:
                desc = desc.replace("{0}", str(args[api]))
                desc_en = desc_en.replace("{0}", str(args[api]))
            writer.writerow([api, name, desc, name_en, desc_en, family])
            key = family_of(family)
            if key not in cache:
                cache[key] = icon(FAMILY_SYMBOL[key])
            cache[key].save(out / "icons" / f"{api}.png")
            gray = ImageOps.grayscale(cache[key].convert("RGB")).convert("RGBA")
            gray.putalpha(cache[key].getchannel("A"))
            gray.save(out / "icons" / f"{api}_gris.png")
    print(f"{out}: succes.csv et icons/")


if __name__ == "__main__":
    main()
