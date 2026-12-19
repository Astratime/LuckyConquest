# Lucky Conquest

Un jeu de combat au tour par tour où l'on se bat avec un **deck de cartes** et une **machine à sous**.
Chaque tour, on joue des cartes pour truquer la machine, on tire le levier, et les symboles alignés
attaquent, protègent, soignent ou rapportent des gains. Trois symboles identiques : **Bingo !**

*In English: Lucky Conquest is a turn-based fighting game played with a deck of cards and a slot
machine. Play cards to rig the reels, pull the lever, and let the symbols fight for you. The game is
available in French and English (Options > Language).*

## Le jeu

### Un tour de combat
1. **Les cartes** : on pioche, puis on joue jusqu'à 4 cartes. Elles renforcent un symbole, forcent un
   rouleau, protègent ou attaquent. Plusieurs cartes forment des **combinaisons** (Paire, Brelan,
   Suite, Couleur, Carré) qui multiplient l'attaque et les gains du tirage.
2. **Le tirage** : il coûte des gains (le prix dépend du lieu). On peut aussi **miser** 5, 10 ou 15 %
   de ses gains : l'attaque et la défense du tour x1,1, x1,2 ou x1,3, et la mise part dans la
   **cagnotte** (une par lieu de l'Exploration, une pour l'Entraînement, une par chapitre de l'Histoire).
   Au prochain Jeu bonus, chaque alignement rapporte sa valeur plus toute la cagnotte.
3. **Le résultat** : chaque symbole agit (épée, bouclier, cœur, pièces…). Deux symboles identiques
   font une Paire, trois font un **Bingo**, avec sa propre mise en scène, et parfois un **Jeu bonus**
   (une grille 6 x 6 et trois tirages).
4. **L'ennemi** joue à son tour, ses cartes et sa propre machine.

À la fin du combat, un **récapitulatif** donne les tours joués, les dégâts infligés et subis, le plus
gros coup, les Bingos et les cartes jouées.

### Les modes
- **Entraînement** : un combat contre le Croupier, pour s'exercer. Il ne rapporte rien.
- **Histoire** : dix chapitres de combats et leurs boss, avec leurs
  cinématiques, puis un mode difficile. Elle ne rapporte pas de pièces.
- **Exploration** : quatre lieux (la Prairie, le Port des Contrebandiers, les Mines d'Or, le Casino
  Englouti), chacun avec quatre donjons, leurs rois, leurs coffres et une règle propre au lieu.
  Ce sont les seuls combats qui rapportent des **pièces**.
- **Table du croupier** : on y compose son deck de 20 cartes (jusqu'à **3 decks enregistrés**, à choisir
  aussi depuis l'Exploration) et les 11 rouleaux de sa machine, et on y fusionne 3 exemplaires d'une
  carte en sa version **« + »**.
- **Boutique** : les pièces achètent des **rangs** (des bonus pour tous les combats), des cartes et des
  rouleaux.

Un **tutoriel** guidé par le Croupier se lance au premier démarrage (il se rejoue depuis les Options).
Les Options règlent aussi l'affichage, la vitesse des animations, le son et la langue, et
l'**accessibilité** : effets réduits, enseignes renforcées (jeu à quatre couleurs : Carreau bleu,
Trèfle vert) et grand texte des infobulles. Elles montrent aussi les **statistiques et les succès**, ainsi que le **bestiaire et la collection** : les ennemis
rencontrés et vaincus, leur fiche, le compte des cartes et des rouleaux possédés, et les cinématiques
déjà vues, à revoir.

## Télécharger et jouer

Les versions à télécharger se trouvent dans les
[Releases](https://github.com/Astratime/LuckyConquest/releases) du dépôt : un zip par système
(Windows, macOS Apple Silicon, macOS Intel, Linux), avec son propre Java. Il n'y a rien à installer :
on dézippe et on lance le jeu.

Le jeu n'est pas signé :
- sur **Windows**, SmartScreen demande de confirmer (*Informations complémentaires* > *Exécuter quand même*) ;
- sur **macOS**, le premier lancement se fait par clic droit > *Ouvrir*.

Le jeu garde trois parties (`lucky-conquest-save`, `lucky-conquest-save-2`, `lucky-conquest-save-3`,
chacune avec une copie de secours `.bak`) dans le dossier de données du système, celui que Steam
Cloud synchronise :
- Windows : `%APPDATA%\LuckyConquest` ;
- macOS : `~/Library/Application Support/LuckyConquest` ;
- Linux et Steam Deck : `~/.local/share/LuckyConquest` (ou `$XDG_DATA_HOME/LuckyConquest`).

Les parties des versions d'avant (dans `~/.prefs`) y sont copiées au premier lancement ; l'ancien
dossier n'est pas effacé. Les fichiers sont signés : modifiés à la main, ils sont refusés. Les
options (affichage, son, langue), les journaux et le rapport de plantage restent dans `~/.prefs`,
communs aux trois parties.

## Jouer à la manette

Le jeu se joue au clavier et à la souris, ou à la manette (Xbox, PlayStation, Steam Deck,
Switch Pro… branchée ou en Bluetooth). La manette pilote le pointeur : tout ce qui se fait
à la souris se fait aussi à la manette.

| Manette (Xbox / PlayStation) | Action |
|---|---|
| Croix ou stick gauche | Sauter au bouton suivant dans cette direction (cadre doré, infobulle) ; régler une option à gauche/droite |
| Stick droit | Déplacer le pointeur librement |
| A / Croix | Clic (valider, jouer une carte) ; tire le levier du duel |
| X / Carré | Clic droit (fiche d'une carte) |
| B / Rond | Retour, fermer une fenêtre |
| Start / Options | Menu pause |
| Y / Triangle | Combat : lancer la machine |
| LB / L1 | Combat : changer la Mise ; ailleurs : onglet précédent |
| RB / R1 | Combat : ouvrir l'échoppe ; ailleurs : onglet suivant |
| Gâchettes LT / RT | Faire défiler (listes, bloc des effets) |

La manette se désactive dans Options > Accessibilité.

## Pour les développeurs

Le jeu est écrit en Java 21 avec [libGDX](https://libgdx.com/).

| Commande | Ce qu'elle fait |
|---|---|
| `./gradlew lwjgl3:run` | Lance le jeu. |
| `./gradlew test` | Lance les tests. |
| `./gradlew :core:simulate` | Simule des milliers de tours et écrit le rapport d'équilibrage (voir plus bas). |
| `./gradlew lwjgl3:packageWinX64` | Fabrique le zip Windows ; aussi `packageMacM1`, `packageMacX64`, `packageLinuxX64` (dans `lwjgl3/build/construo/dist`). |

### Organisation du code
- `core` : tout le jeu.
  - `entities` : les règles (cartes, symboles, ennemis, combinaisons, Jeu bonus…).
  - `controllers` : le déroulement d'un combat (`GameController`, résolution des tirages).
  - `screens` et `views` : les écrans et leurs éléments ; `animations` : les mises en scène.
  - `progress` : le profil du joueur (collection, deck, pièces, rangs, sauvegarde, statistiques, succès).
- `lwjgl3` : le lanceur pour ordinateur.
- `assets` : images, sons, polices, cartes (`assets/cards`) et traductions (`assets/i18n/en/`).
  Chaque texte du jeu est écrit en français dans le code et traduit dans un des fichiers de `assets/i18n/en/`,
  par thème (`cartes.json`, `ennemis.json`, `histoire.json`…, liste dans `Lang.PARTS`). Dans chaque fichier
  les textes sont rangés **par ordre alphabétique** : un nouveau texte va à sa place, pas à la fin.
  Des tests vérifient qu'aucun ne manque, que l'ordre est respecté et qu'aucun texte n'est en double.
- `tools/sounds` : le générateur des bruitages (`python3 generate_sounds.py <nom>`).

### Simulateur d'équilibrage
`./gradlew :core:simulate` fait jouer un robot avec le vrai moteur du jeu et écrit
`core/build/simulation/equilibrage.md` :
1. **Tirages** : ce que rapporte un tirage, en coûts de tirage, par lieu (objectif : 0 à 5 en gains
   de base), avec la part de Paires, de Bingos et de dette ;
2. **Jeu bonus** : ses gains moyens (objectif : environ 100 coûts de tirage sur la machine classique) ;
3. **Donjons** : la part de victoires et les pièces gagnées par donjon, selon le rang du joueur ;
4. **Joueur au maximum** : les donjons du Port, des Mines et du Casino avec des decks de cartes « + »,
   les rouleaux rares et des achats à l'échoppe, du rang Flambeur à Légende du Jackpot ;
5. **Progression** : le premier rang qui gagne chaque donjon, et combien de descentes il faut pour
   payer chaque rang.

Le robot joue moins bien qu'un vrai joueur : le rapport sert à comparer le jeu avant et après un
changement de règles. `-Pquick` donne un essai rapide. Une version courte tourne avec les tests et
vérifie que les objectifs des tirages et du Jeu bonus sont tenus.

### Exécutables
Le workflow GitHub **Exécutables** fabrique les quatre zips :
- lancé à la main depuis l'onglet *Actions* (*Run workflow*), les zips sont en bas de la page du lancement ;
- en poussant une étiquette `v*` (par exemple `git tag v1.0.0 && git push origin v1.0.0`), ils sont
  aussi publiés dans une Release, dont le lien se partage.
