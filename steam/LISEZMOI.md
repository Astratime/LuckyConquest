# Version Steam : fabrication et envoi

## Fabriquer
GitHub > **Actions > Steam > Run workflow**. Le workflow `.github/workflows/steam.yml` :
1. fabrique le jeu pour Windows, Mac (Apple Silicon et Intel) et Linux avec `-Psteam -Pobfuscate`
   (pas de mode ADMIN, assets brouillés, code obfusqué) ;
2. prépare 3 dépôts avec `tools/steam/depots.sh` : `windows/`, `linux/` (aussi pour le Steam Deck)
   et `mac/` (une seule **app universelle** : un petit script choisit le Java Apple Silicon ou Intel),
   chacun avec le dossier `licences/` ;
3. met le tout dans `LuckyConquest-steam-depots.tar.gz`, à télécharger en bas de la page.

Les mêmes dépôts se préparent à la main : `./gradlew :lwjgl3:packageWinX64 :lwjgl3:packageMacM1
:lwjgl3:packageMacX64 :lwjgl3:packageLinuxX64 -Psteam -Pobfuscate`, puis
`tools/steam/depots.sh lwjgl3/build/construo/dist steam-depots`.

## Réglages Steamworks (une seule fois)
- **Dépôts** (SteamPipe > Depots) : garder les 3 proposés par Steam, App ID + 1, + 2, + 3,
  et leur mettre le système : + 1 Windows, + 2 macOS, + 3 Linux + SteamOS. Les ajouter au paquet.
- **Options de lancement** (Installation > General) :
  | Système | Exécutable |
  |---|---|
  | Windows | `Lucky Conquest.exe` |
  | macOS | `Lucky Conquest.app` |
  | Linux + SteamOS | `Lucky Conquest` |
- **Steam Cloud** (Steam Cloud > Auto-Cloud), quota 10 Mo, 50 fichiers. Une racine par système :
  | Racine | Sous-dossier | Motif | Système |
  |---|---|---|---|
  | `WinAppDataRoaming` | `LuckyConquest` | `*` | Windows |
  | `MacAppSupport` | `LuckyConquest` | `*` | macOS |
  | `LinuxXdgDataHome` | `LuckyConquest` | `*` | Linux |
- **Succès** : les créer avec les noms d'API de `tools/steam/succes_steam.py` (fichier `succes.csv`),
  et leurs icônes (dossier `icons/`).
- **App ID** : le mettre dans `lwjgl3/src/main/java/fr/astratime/lucky/lwjgl3/SteamStore.java`
  (`APP_ID`) : le jeu ouvert hors de Steam se fera relancer par Steam.

## Envoyer automatiquement (facultatif)
Dans le dépôt GitHub, Settings > Secrets and variables > Actions :
- variable `STEAM_APP_ID` : l'App ID ;
- secret `STEAM_USERNAME` : un compte Steam dédié à l'envoi, avec le droit « Modifier les données
  de l'app » et « Publier » sur le jeu, Steam Guard par e-mail ;
- secret `STEAM_CONFIG_VDF` : le fichier `config/config.vdf` de ce compte, encodé en base64, après
  une première connexion à `steamcmd` (voir la doc de l'action game-ci/steam-deploy).

Puis cocher « Envoyer sur Steam » au lancement du workflow. La build part sur la branche `beta` :
la passer en branche par défaut se fait dans Steamworks (SteamPipe > Builds).

## À tester sur un vrai Mac
Le lanceur universel (`Contents/MacOS/Lucky Conquest`, un script) n'a pas pu être essayé sur un Mac.
À vérifier : le jeu se lance par Steam sur un Mac Apple Silicon et sur un Mac Intel.
