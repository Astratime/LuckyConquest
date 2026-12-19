#!/usr/bin/env bash
# Prépare les dossiers des dépôts Steam (SteamPipe) à partir des zips de construo.
#
#   tools/steam/depots.sh <dossier_des_zips> <dossier_de_sortie>
#
# Le dossier des zips contient les 4 zips de :lwjgl3:package* (noms contenant
# winX64, linuxX64, macM1, macX64). Sortie :
#   <sortie>/windows/  -> « Lucky Conquest.exe »
#   <sortie>/linux/    -> « Lucky Conquest » (aussi pour le Steam Deck)
#   <sortie>/mac/      -> « Lucky Conquest.app » universelle : Apple Silicon et Intel,
#                         le bon Java est choisi au lancement
# Le dossier licences/ du dépôt est copié à côté du jeu dans chaque dépôt.
set -euo pipefail

ZIPS="$(cd "$1" && pwd)"
OUT="$2"
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
APP="Lucky Conquest"

find_zip() { find "$ZIPS" -maxdepth 2 -name "*$1*.zip" | head -n 1; }

rm -rf "$OUT"
mkdir -p "$OUT/windows" "$OUT/linux" "$OUT/mac" "$OUT/tmp"

unzip -q "$(find_zip winX64)"   -d "$OUT/windows"
unzip -q "$(find_zip linuxX64)" -d "$OUT/linux"
chmod +x "$OUT/linux/$APP"

# Mac universel : l'app Apple Silicon sert de base, ses fichiers passent dans
# MacOS/arm64, ceux de l'app Intel dans MacOS/x86_64, et un petit script lance
# le bon. Les deux apps viennent du même .jar : seuls le lanceur et Java changent.
unzip -q "$(find_zip macM1)"  -d "$OUT/tmp/arm64"
unzip -q "$(find_zip macX64)" -d "$OUT/tmp/x86_64"
cp -R "$OUT/tmp/arm64/$APP.app" "$OUT/mac/"
MACOS="$OUT/mac/$APP.app/Contents/MacOS"
rm -rf "${MACOS:?}"/*
for arch in arm64 x86_64; do
  mkdir -p "$MACOS/$arch"
  cp -R "$OUT/tmp/$arch/$APP.app/Contents/MacOS/." "$MACOS/$arch/"
  chmod +x "$MACOS/$arch/$APP"
done
cat > "$MACOS/$APP" <<'LAUNCH'
#!/bin/sh
# Lance la version Apple Silicon (arm64) ou Intel (x86_64) du jeu.
DIR="$(cd "$(dirname "$0")" && pwd)"
ARCH=x86_64
if [ "$(uname -m)" = "arm64" ] || [ "$(sysctl -in sysctl.proc_translated 2>/dev/null)" = "1" ]; then
  ARCH=arm64
fi
cd "$DIR/$ARCH" && exec "./Lucky Conquest" "$@"
LAUNCH
chmod +x "$MACOS/$APP"
rm -rf "$OUT/tmp"

if [ -d "$ROOT/licences" ]; then
  for depot in windows linux mac; do cp -R "$ROOT/licences" "$OUT/$depot/licences"; done
fi

echo "Dépôts Steam prêts dans $OUT :"
du -sh "$OUT"/*
