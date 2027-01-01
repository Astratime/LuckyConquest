package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.tower.Chapter;
import fr.astratime.lucky.progress.PlayerStats.ReelStat;
import fr.astratime.lucky.i18n.Lang;

/**
 * Les succès : un objectif, et une petite récompense en pièces versée une
 * seule fois, quand il est atteint (voir {@link PlayerProfile#checkAchievements()}).
 *
 * Récompense (recalée le 2026-11-13) : environ une descente du rang où le succès s'obtient d'habitude
 * (Prairie 50 k à 250 k, Fête foraine 1 à 3 M, Port 20 à 50 M, Mines 200 à 300 M, Casino 0,5 à 1 Md, Désert 5 à 10 Md).
 */
public enum Achievement {
    // Combats
    FIRST_WIN("Première victoire", "Gagner un combat.", 50_000),
    VETERAN("Vétéran", "Gagner 50 combats.", 2_000_000),
    FIRST_BINGO("Premier Bingo", "Réussir un Bingo.", 50_000),
    HUNDRED_BINGOS("Machine à Bingos", "Réussir 100 Bingos.", 20_000_000),
    BINGO_COLLECTOR("Collectionneur", "Réussir le Bingo de 10 symboles différents.", 2_000_000),
    BONUS_GAME("Partie bonus", "Jouer un Jeu bonus.", 100_000),
    SQUARE("Carré d'as", "Réussir un Carré.", 100_000),
    MILLION_HIT("Coup d'un million", "Infliger 1 million de dégâts en un coup.", 1_000_000),
    BILLION_HIT("Coup de dix millions", "Infliger 10 millions de dégâts en un coup.", 200_000_000),
    HIGH_ROLLER("Gros joueur", "Gagner 10 millions de gains en combat, au total.", 2_000_000),
    CHAMPION("Champion", "Gagner 250 combats.", 50_000_000),
    CLOSE_CALL("Sur le fil", "Gagner un combat avec moins de 10 % de ses PV.", 100_000),
    FLAWLESS("Intouchable", "Finir un combat gagné avec tous ses PV.", 100_000),
    THOUSAND_SPINS("Mille tirages", "Lancer 1 000 tirages.", 2_000_000),
    BINGO_KING("Roi du Bingo", "Réussir 500 Bingos.", 1_000_000_000L),
    GREAT_COLLECTOR("Grand collectionneur", "Réussir le Bingo de 25 symboles différents.", 1_000_000_000L),
    BONUS_REGULAR("Habitué du bonus", "Jouer 25 Jeux bonus.", 20_000_000),
    SQUARE_MASTER("Maître des Carrés", "Réussir 25 Carrés.", 20_000_000),
    TEN_BILLION_HIT("Coup de cent millions", "Infliger 100 millions de dégâts en un coup.", 1_000_000_000L),
    BILLIONAIRE("Milliardaire", "Gagner 1 milliard de gains en combat, au total.", 200_000_000),
    // Exploration
    FIRST_DUNGEON("Premier donjon", "Vider un donjon.", 100_000),
    PRAIRIE("Maître de la prairie", "Vider les 4 donjons de la prairie.", 250_000),
    FOIRE("Roi de la fête", "Vider les 4 donjons de la Fête foraine.", 3_000_000),
    RAPIDE("Contrôleur de nuit", "Vider les 4 donjons du Rapide de Minuit.", 12_000_000),
    PORT("Loup de mer", "Vider les 4 donjons du Port des Contrebandiers.", 50_000_000),
    PALACE("Client de marque", "Vider les 4 donjons du Palace des Neiges.", 120_000_000),
    MINES("Chercheur d'or", "Vider les 4 donjons des Mines d'Or.", 300_000_000),
    MANOIR("Chasseur de fantômes", "Vider les 4 donjons du Manoir hanté.", 600_000_000),
    CASINO("Maître du Casino", "Vider les 4 donjons du Casino Englouti.", 1_000_000_000L),
    TEMPLE("Élu du destin", "Vider les 4 donjons du Temple du Destin.", 3_000_000_000L),
    DESERT("Tueur de dragon", "Vider les 4 donjons du Désert de Braise.", 5_000_000_000L),
    GREAT_EXPLORER("Grand explorateur", "Vider tous les donjons de l'Exploration.", 5_000_000_000L),
    // Exploration difficile (2026-11-20 : environ une descente médiane du lieu, joueur malin, au Prestige où il s'ouvre)
    HARD_PRAIRIE("Prairie sans pitié", "Vider les 4 donjons de la prairie en mode difficile.", 50_000_000_000L),
    HARD_FOIRE("Fête sans pitié", "Vider les 4 donjons de la Fête foraine en mode difficile.", 100_000_000_000L),
    HARD_RAPIDE("Rapide sans pitié", "Vider les 4 donjons du Rapide de Minuit en mode difficile.", 150_000_000_000L),
    HARD_PORT("Port sans pitié", "Vider les 4 donjons du Port des Contrebandiers en mode difficile.", 200_000_000_000L),
    HARD_PALACE("Palace sans pitié", "Vider les 4 donjons du Palace des Neiges en mode difficile.", 250_000_000_000L),
    HARD_MINES("Mines sans pitié", "Vider les 4 donjons des Mines d'Or en mode difficile.", 300_000_000_000L),
    HARD_MANOIR("Manoir sans pitié", "Vider les 4 donjons du Manoir hanté en mode difficile.", 400_000_000_000L),
    HARD_CASINO("Casino sans pitié", "Vider les 4 donjons du Casino Englouti en mode difficile.", 500_000_000_000L),
    HARD_TEMPLE("Temple sans pitié", "Vider les 4 donjons du Temple du Destin en mode difficile.", 700_000_000_000L),
    HARD_DESERT("Désert sans pitié", "Vider les 4 donjons du Désert de Braise en mode difficile.", 1_000_000_000_000L),
    FORTUNE("Fortune faite", "Gagner 1 milliard de pièces en Exploration, au total.", 300_000_000),
    // Histoire (2026-11-29 : succès revus pour qu'ils restent faisables, voir les seuils dans PlayerProfile#isAchieved)
    COMET("Comète abattue", "Finir le chapitre {0} de l'Histoire.", 250_000),
    HALFWAY("Mi-chemin", "Finir le chapitre {0} de l'Histoire.", 30_000_000),
    ORIGIN("Fin de la Machine", "Finir le chapitre {0} de l'Histoire.", 1_000_000_000L),
    HARD_CHAPTER("Sans pitié", "Finir un chapitre de l'Histoire en mode difficile.", 200_000_000),
    HARD_TOWER("Histoire domptée", "Finir les {0} chapitres de l'Histoire en mode difficile.", 10_000_000_000L),
    ENDLESS_5("Toujours plus haut", "Gagner l'étage 2 du mode sans fin.", 500_000_000),
    ENDLESS_10("Vertige", "Gagner l'étage 4 du mode sans fin.", 5_000_000_000L),
    // Progression
    FIRST_RANK("Premier rang", "Acheter un rang à la boutique.", 1_000_000),
    UPGRADED_CARD("Carte en or", "Fusionner une carte « + » à la Table du croupier.", 200_000_000),
    GOLDSMITH("Orfèvre", "Avoir 5 cartes « + » différentes.", 1_000_000_000L),
    REEL_COLLECTOR("Mécanicien", "Posséder 10 rouleaux achetés ou gagnés.", 200_000_000),
    LEGEND("Légende vivante", "Acheter le rang Légende du Jackpot.", 10_000_000_000L),
    // Bestiaire
    HUNTER("Chasseur", "Vaincre 50 ennemis différents.", 200_000_000),
    FULL_BESTIARY("Bestiaire complet", "Vaincre tous les ennemis du bestiaire.", 10_000_000_000L),
    // Ennemis dorés (2026-11-20) : le premier se croise vers la Fête foraine, le dernier au Désert
    GOLDEN_FIRST("Éclat d'or", "Vaincre un ennemi doré.", 1_000_000),
    GOLDEN_ALL("Chasseur d'or", "Vaincre la version dorée de tous les soldats.", 5_000_000_000L),
    // Nouveau contenu (2026-11-23) : récompense à l'échelle du lieu ou du mode où on l'obtient
    RIVAL_MET("Un masque dans la foule", "Croiser le Joueur Masqué.", 3_000_000),
    RIVAL_UNMASKED("Bas les masques", "Vaincre le Joueur Masqué dans le Désert de Braise.", 5_000_000_000L),
    CROUPIER_DOWN("Nouveau Croupier", "Vaincre le Croupier.", 20_000_000_000L),
    FULL_NOTEBOOK("Carnet complet", "Trouver les {0} pages du Carnet.", 3_000_000_000L),
    CINEPHILE("Cinéphile", "Voir toutes les cinématiques.", 5_000_000_000L),

    // Défis (retour d'un testeur, 2027-01-01) : jouer un rouleau précis ; ils débloquent le style Trophée.
    // Seuls l'Exploration et l'Histoire comptent. Récompense : une descente du rang où le rouleau s'achète.
    CHALLENGE_CHERRY("Cueilleur de cerises", "Infliger 1 million de dégâts en tout avec la Cerise.", 1_000_000,
        ReelStat.DAMAGE, Symbol.CHERRY, 1_000_000L),
    CHALLENGE_SEVEN("Sept de chance", "Réussir 10 Bingos de Sept.", 20_000_000,
        ReelStat.BINGOS, Symbol.SEVEN, 10),
    CHALLENGE_PIGGY("Économe", "Gagner 25 combats avec la Tirelire dans ta machine.", 50_000_000,
        ReelStat.WINS, Symbol.PIGGY_BANK, 25),
    CHALLENGE_DIE("Fou du dé", "Gagner 25 combats avec le Dé dans ta machine.", 300_000_000,
        ReelStat.WINS, Symbol.DIE, 25),
    CHALLENGE_STAR("Sous les étoiles", "Gagner 25 combats avec l'Étoile dans ta machine.", 300_000_000,
        ReelStat.WINS, Symbol.STAR, 25),
    CHALLENGE_SCYTHE("Faucheur", "Infliger 10 millions de dégâts en tout avec la Faux.", 300_000_000,
        ReelStat.DAMAGE, Symbol.SCYTHE, 10_000_000L),
    CHALLENGE_SWORD("Fine lame", "Infliger 100 millions de dégâts en tout avec l'Épée.", 1_000_000_000L,
        ReelStat.DAMAGE, Symbol.SWORD, 100_000_000L),
    CHALLENGE_CROWN("Couronné", "Réussir 5 Bingos de Couronne.", 1_000_000_000L,
        ReelStat.BINGOS, Symbol.CROWN, 5),
    CHALLENGE_BOMB("Artificier", "Gagner 25 combats avec la Bombe dans ta machine.", 5_000_000_000L,
        ReelStat.WINS, Symbol.BOMB, 25);

    private final String name;
    private final String description;
    private final long   reward;
    /** Défi : le compteur, le rouleau et l'objectif ; {@code null} pour un succès ordinaire. */
    private final ReelStat challengeStat;
    private final Symbol   challengeReel;
    private final long     challengeGoal;

    Achievement(String name, String description, long reward) {
        this(name, description, reward, null, null, 0);
    }

    Achievement(String name, String description, long reward, ReelStat stat, Symbol reel, long goal) {
        this.name          = name;
        this.description   = description;
        this.reward        = reward;
        this.challengeStat = stat;
        this.challengeReel = reel;
        this.challengeGoal = goal;
    }

    /** @return {@code true} pour un défi : un objectif avec un rouleau précis. */
    public boolean isChallenge() { return challengeStat != null; }

    /** @return le compteur du défi ({@code null} pour un succès ordinaire). */
    public ReelStat getChallengeStat() { return challengeStat; }

    /** @return le rouleau du défi ({@code null} pour un succès ordinaire). */
    public Symbol getChallengeReel() { return challengeReel; }

    /** @return l'objectif du défi (0 pour un succès ordinaire). */
    public long getChallengeGoal() { return challengeGoal; }

    /** @return le nombre de défis. */
    public static int challengeCount() {
        int count = 0;
        for (Achievement achievement : values()) if (achievement.isChallenge()) count++;
        return count;
    }

    /** @return le nom du succès, dans la langue choisie. */
    public String getName() { return Lang.t(name); }

    /** @return l'objectif du succès, dans la langue choisie. */
    public String getDescription() {
        // Les chapitres de la Tour se lisent à leur numéro du moment (la Tour est passée à 10 chapitres).
        return switch (this) {
            case COMET      -> Lang.f(description, Chapter.GENESE.getNumber());
            case HALFWAY    -> Lang.f(description, Chapter.ECLATS_DISPERSES.getNumber());
            case ORIGIN     -> Lang.f(description, Chapter.last().getNumber());
            case HARD_TOWER -> Lang.f(description, Chapter.values().length);
            case FULL_NOTEBOOK -> Lang.f(description, Notebook.size());
            default         -> Lang.t(description);
        };
    }

    /** @return l'objectif du succès en français, avant d'y mettre les numéros de chapitre (clé de traduction). */
    public String getDescriptionKey() { return description; }

    /** @return les pièces versées quand le succès est atteint. */
    public long getReward() { return reward; }
}
