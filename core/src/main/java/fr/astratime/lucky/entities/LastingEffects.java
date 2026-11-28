package fr.astratime.lucky.entities;

import fr.astratime.lucky.i18n.Lang;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Effets de cartes qui durent plus d'un tour, pour le combat en cours,
 * affichés dans le panneau latéral :
 *  - symboles retirés des rouleaux (Recyclage, pour quelques tours) ;
 *  - bonus de gains (Porte-bonheur, jusqu'à la fin du combat) ;
 *  - Corruption (attaque et défense des symboles décuplées, quelques tours) ;
 *  - Dans la manche (plus de cartes jouables par tour, quelques tours) ;
 *  - Coffres-forts (gains mis de côté, rendus doublés quelques tours plus tard) ;
 *  - les jauges des couleurs, remplies au fil du combat et vidées par leur As :
 *    Lames (Pique), Sang (Coeur) et Coffre (Carreau) ;
 *  - Veine d'or (gains x3, quelques tours) et Bulle d'air (la règle du lieu ne
 *    joue plus, quelques tours) ;
 *  - les mauvais sorts des ennemis de l'Exploration, pour le prochain tour :
 *    Grignotage, Aveuglement, Chant (à la pioche) ; Ivresse, Pépite (au tirage) ;
 *  - les parades des cartes des coffres des lieux : Piège à rats, Lanterne,
 *    Bouchons d'oreille, Étai, Lampe à carbure, Cage à requin, Ancre, et la
 *    Trempe qui renforce l'attaque à chaque tour.
 */
public class LastingEffects {

    /** Symboles retirés des rouleaux, avec le nombre de tirages restants avant leur retour. */
    private final Map<Symbol, Integer> removedSymbols = new EnumMap<>(Symbol.class);
    /** Bonus de gains pour tout le combat (0.5 = +50 %), cumulé sur les Porte-bonheur joués. */
    private float gainBonus = 0f;
    /** Tirages restants sous l'effet de la Corruption (0 : inactive). */
    private int corruptionTurns = 0;
    /** Dans la manche : cartes jouables par tour tant qu'il reste des tours d'effet. */
    private int extraPlays = 0;
    /** Tours restants sous l'effet de Dans la manche (0 : inactif). */
    private int extraPlaysTurns = 0;
    /** Lames (Pique) : chacune ajoute de l'attaque à tous les symboles. */
    private int blades = 0;
    /** Sang (Coeur) : soin reçu au-delà des PV max. */
    private int blood  = 0;
    /** Coffre (Carreau) : bouclier resté inutilisé à la fin des tours. */
    private int vault  = 0;
    /** Bonne étoile : jauge de Trèfle, chance qu'une Paire devienne un Bingo. */
    private int luckyStar = 0;
    /** Rouleau bloqué au prochain tirage par le Rouleau interdit de l'ennemi (-1 : aucun). */
    private int forbiddenReel = -1;
    /** Rien ne va plus : rouleaux bloqués sur un symbole vide au prochain tirage. */
    private final Set<Integer> voidReels = new TreeSet<>();
    /** Court-circuit : rouleaux dont le meilleur devient le pire au prochain tirage. */
    private int shortCircuits;
    /** Avantage de la maison : baisses des gains du prochain tirage. */
    private int houseEdges;
    /** Saisies des combinaisons du Croupier : au prochain tour, ses combinaisons ne comptent qu'à moitié. */
    private int comboSeizures;
    /** Éboulement : cartes de moins à la prochaine pioche. */
    private int rockfalls;
    /** Berceuse (Rapide de Minuit) : cartes jouées qui s'endormiront au prochain tour. */
    private int lullabies;
    /** Malédiction (Manoir hanté) : meilleures cartes piochées qui retourneront sous la pioche au prochain tour. */
    private int maledictions;
    /** Vertige (L'Ascension) : cartes jouées en moins au prochain tour, puis celles en moins pour ce tour. */
    private int vertigos, dizzy;
    /** Fils (Manoir hanté) : plus faibles cartes de la main jouées d'office au prochain tour. */
    private int strings;
    /** Scellés (le Notaire du hasard) : cartes de moins à jouer au prochain tour. */
    private int seals;
    /** Aspirations de la Machine Originelle : une règle par rouleau menacé au prochain tirage. */
    private final List<fr.astratime.lucky.entities.enemy.AspirationRule> aspirations = new ArrayList<>();
    /** Coffres-forts : gains mis de côté (déjà doublés) et tours restants avant leur ouverture. */
    private final List<double[]> safes = new ArrayList<>();
    /** Veine d'or : tirages restants dont les gains sont multipliés (0 : inactive). */
    private int goldVeinTurns = 0;
    /** Bulle d'air : tours restants pendant lesquels la règle du lieu ne joue pas (0 : inactive). */
    private int bubbleTurns = 0;
    /** Grignotage : cartes rongées dans la main, à la prochaine pioche. */
    private int nibbles = 0;
    /** Machine abandonnée du carrefour : symbole qui sort 2 fois plus souvent pendant tout le combat ({@code null} : aucun). */
    private Symbol favoredSymbol;
    /** Table truquée du Croupier : rouleau imposé ({@code -1} : aucun), son symbole et les tirages restants. */
    private int riggedReel = -1;
    private Symbol riggedSymbol;
    private int riggedTurns = 0;
    /** Gel (Palace des Neiges) : rouleaux gelés (ils gardent le symbole du dernier tirage) et tirages restants. */
    private final java.util.Set<Integer> frozenReels = new java.util.TreeSet<>();
    private int frozenTurns = 0;
    /** Aveuglement : cartes de la prochaine main piochées face cachée (une par Aveuglement, ils se cumulent). */
    private int blindCards = 0;
    /** Chant : cartes de la prochaine main jouées d'office, au hasard. */
    private int songs = 0;
    /** Ivresse : rouleaux qui tourneront deux fois au prochain tirage (le pire résultat reste). */
    private int drunk = 0;
    /** Pépite : au prochain tirage, les symboles de gain ne rapportent rien. */
    private int nuggetDraws = 0;
    /** Gains devenus faux (Fausse monnaie) : ils disparaissent au prochain tirage, sauf ce qui est dépensé avant. */
    private double fakeGains = 0;
    /** Taxes (le Comptable) pour le prochain tour : chaque carte jouée paie autant de fois la Taxe. */
    private int taxes = 0;
    /** Taxes du tour d'après (Redressement : une Taxe qui dure 2 tours). */
    private int laterTaxes = 0;
    /** Règle changée par le Directeur des Jeux ({@code null} : aucune), et ses tirages restants. */
    private HouseRule houseRule;
    private int houseRuleTurns = 0;
    /** Piège à rats : mauvais sorts de l'ennemi sur la main (Grignotage, Aveuglement, Chant, Abordage, Fouille) annulés. */
    private int traps = 0;
    /** Lanterne : pioches restantes où la main ne peut pas être cachée. */
    private int lanternDraws = 0;
    /** Bouchons d'oreille : pioches restantes où le Chant n'a pas d'effet. */
    private int earplugDraws = 0;
    /** Étai : tours restants où le Forage ne perce pas le bouclier. */
    private int propTurns = 0;
    /** Lampe à carbure : coups de grisou à éviter. */
    private int lamps = 0;
    /** Cage à requin : tours restants où l'ennemi ne peut rien prendre aux gains. */
    private int cageTurns = 0;
    /** Ancre : tours restants où la marée haute ne retire pas d'attaque. */
    private int anchorTurns = 0;
    /** Trempe : bonus d'attaque gagné à chaque tour, et bonus atteint, en %. */
    private int temperCards = 0;
    private int temperPercent = 0;
    /** Cocktail des abysses : cartes jouables en plus, ce tour seulement. */
    private int bonusPlays = 0;
    /** Filon (carte du Coeur de la montagne) : soin à la fin du prochain tour de l'ennemi, en % des PV max. */
    private int pendingHealPercent = 0;
    /** Rouleaux qui ont une mémoire : Tirelire, Ancre, Roi démon, Apôtre de la Chance. */
    private final ReelGauges reelGauges = new ReelGauges();
    /** Archétypes du Valet à l'As : Sceptre du roi, cartes du tour d'avant, Ressorts et Coucous. */
    private final CourtAndClock courtAndClock = new CourtAndClock();
    /** Cartes à usure (Bougie, Graine) : ce qu'elles retiennent pendant le combat. */
    private final WearCards wearCards = new WearCards();

    // ----- Archétypes de deck -----
    /** Symboles arrêtés sur les rouleaux au dernier tirage, Jokers compris ({@code null} : aucun tirage encore). */
    private Symbol[] lastDrawn;
    /** Rire du Joker : cartes piochées en plus à la prochaine pioche. */
    private int nextDraws = 0;
    /** Chapeau du Lutin : tirages restants où chaque coup rapporte des gains, et combien (% d'un coût de tirage). */
    private int hatTurns = 0;
    private int hatPercent = 0;
    private int jokerBox = 0;      // Diable en boîte : Joker en plus jusqu'à la fin du combat
    private int hoardTurns = 0;    // Magot du dragon : tirages restants
    private int hoardSpins = 0;    // Magot du dragon : gains par coup, en coûts de tirage
    private int hoardStep = 0;     // Magot du dragon : attaque en plus par coup, en %
    private int hoardMax = 0;      // Magot du dragon : attaque en plus au plus, en %
    private int hoardPercent = 0;  // Magot du dragon : attaque en plus gagnée, en %
    /** Rente viagère : tours restants, Créances posées et gains (en coûts de tirage) à chacun. */
    private int annuityTurns = 0;
    private int annuityClaims = 0;
    private int annuitySpins = 0;
    /** Martingale : tirages ratés d'affilée (au plus {@link #MAX_MARTINGALE}), et ses bonus par tirage raté, en %. */
    private int martingale = 0;
    private int martingaleAttack = 0;
    private int martingalePair = 0;

    /** Bout de l'arc-en-ciel : cartes à glisser dans la pioche du joueur après ce tirage, par id. */
    private final List<String> deckCards = new ArrayList<>();

    /** Tirages ratés d'affilée que la Martingale peut cumuler. */
    /** Fête foraine et Désert : Jonglage (cartes), Frayeur, Tunnel, Tourniquet, Lot truqué, Jeu truqué (diviseur), Péage. */
    private int juggles = 0;
    private int scares = 0;
    private int tunnels = 0;
    private int turnstiles = 0;
    private int riggedPrizes = 0;
    private int riggedGame = 0;
    private int tolls = 0;
    /** Lettres de change : Créances posées sur le joueur. */
    private int bills = 0;
    /** Venins : tours restants de chacun. */
    private final List<Integer> venoms = new ArrayList<>();

    public static final int MAX_MARTINGALE = 3;

    /** Règles que peut changer le Directeur des Jeux (Nouvelle règle). */
    public enum HouseRule {
        /** Les combinaisons de cartes ne comptent plus. */
        NO_COMBOS("Sans combinaisons", "LES COMBINAISONS NE COMPTENT PLUS"),
        /** Les rouleaux ne peuvent plus faire de Bingo. */
        NO_BINGO("Sans Bingo", "BINGO INTERDIT"),
        /** Chaque rouleau tourne deux fois et garde le pire résultat. */
        DOUBLE_SPIN("Rouleaux x2", "TES ROULEAUX TOURNENT DEUX FOIS");

        private final String shortName;
        private final String announce;

        HouseRule(String shortName, String announce) {
            this.shortName = shortName;
            this.announce  = announce;
        }

        /** @return le nom court de la règle (panneau des effets). */
        public String getShortName() { return Lang.t(shortName); }
        /** @return le texte qui annonce la règle. */
        public String getAnnounce() { return Lang.t(announce); }
    }

    /** Retire {@code symbol} des rouleaux pour les {@code turns} prochains tirages (prolonge s'il l'est déjà). */
    public void removeSymbol(Symbol symbol, int turns) {
        removedSymbols.merge(symbol, turns, Math::max);
    }

    /** @return les symboles retirés et leurs tirages restants (vue non modifiable, dans l'ordre des symboles). */
    public Map<Symbol, Integer> getRemovedSymbols() {
        return Collections.unmodifiableMap(removedSymbols);
    }

    /** Ajoute {@code bonus} au bonus de gains du combat (0.5 = +50 %). */
    public void addGainBonus(float bonus) { gainBonus += bonus; }

    /** @return le bonus de gains du combat (0 si aucun). */
    public float getGainBonus() { return gainBonus; }

    /** Active la Corruption pour les {@code turns} prochains tirages (prolonge si elle l'est déjà). */
    public void addCorruption(int turns) { corruptionTurns = Math.max(corruptionTurns, turns); }

    /** @return les tirages restants sous l'effet de la Corruption (0 si inactive). */
    public int getCorruptionTurns() { return corruptionTurns; }

    /**
     * Dans la manche : {@code plays} cartes jouables par tour pendant les
     * {@code turns} prochains tours, celui-ci compris (prolonge et garde la
     * meilleure limite si l'effet est déjà actif).
     */
    public void addExtraPlays(int plays, int turns) {
        extraPlays      = Math.max(extraPlays, plays);
        extraPlaysTurns = Math.max(extraPlaysTurns, turns);
    }

    /** @return les cartes jouables par tour sous Dans la manche, ou 0 s'il est inactif. */
    public int getExtraPlays() { return extraPlaysTurns > 0 ? extraPlays : 0; }

    /** @return les tours restants sous Dans la manche (0 s'il est inactif). */
    public int getExtraPlaysTurns() { return extraPlaysTurns; }

    /** Ajoute {@code count} Lames. */
    public void addBlades(int count) { blades += count; }
    /** @return le nombre de Lames. */
    public int getBlades() { return blades; }
    /** Vide les Lames. @return leur nombre avant d'être vidées */
    public int consumeBlades() { int n = blades; blades = 0; return n; }

    /**
     * Sang maximum d'une jauge qui n'appartient à aucun joueur (tests, aperçus). Celle d'un joueur se compte en PV max
     * ({@link #BLOOD_CAP_MAX_HP}) : l'As de Coeur la vide en Puissance à +1 par PV max de Sang.
     */
    public static final int MAX_BLOOD = 10_000;
    /**
     * Sang maximum d'un joueur, en nombre de PV max (2026-11-20, Astra : « difficilement +1 de Puissance ») : 5, le
     * plafond de Puissance du Sang. Avant, 10 000 fixes ne valaient plus que +1,4 pour une Légende (7 100 PV) et
     * +0,26 au Prestige V.
     */
    public static final int BLOOD_CAP_MAX_HP = 5;

    private int maxBlood = MAX_BLOOD;

    /** Le Sang de ce joueur se garde jusqu'à {@link #BLOOD_CAP_MAX_HP} fois ses PV max {@code maxHp}. */
    public void setMaxBloodFromHp(int maxHp) {
        maxBlood = (int) Math.min(Integer.MAX_VALUE, (long) maxHp * BLOOD_CAP_MAX_HP);
        blood = capBlood(blood);
    }

    /** @return le Sang maximum de cette jauge. */
    public int getMaxBlood() { return maxBlood; }

    /** Ajoute {@code amount} au Sang, sans dépasser {@link #getMaxBlood()}. */
    public void addBlood(int amount) { blood = capBlood((long) blood + amount); }
    /** @return la réserve de Sang. */
    public int getBlood() { return blood; }
    /** Vide le Sang. @return la réserve avant d'être vidée */
    public int consumeBlood() { int n = blood; blood = 0; return n; }

    /** Pacte de sang : retire {@code percent} % du Sang (arrondi au-dessus). @return le Sang pris */
    public int takeBlood(int percent) {
        int taken = (int) Math.min(blood, (long) Math.ceil(blood * Math.min(100, percent) / 100.0));
        blood -= taken;
        return taken;
    }

    private int capBlood(long value) { return (int) Math.max(0, Math.min(maxBlood, value)); }

    /**
     * Coffre maximum de départ (Astra 2026-11-04), celui d'une jauge qui n'appartient à aucun joueur. Celui d'un
     * joueur suit son coup de référence ({@link #VAULT_CAP_REFERENCE_HITS}), sans descendre sous cette valeur.
     */
    public static final int MAX_VAULT = 150_000;
    /**
     * Coffre maximum d'un joueur, en coups de référence (2026-11-28) : 50, soit Puissance +5 (le plafond) pour
     * l'As de Carreau, qui donne +1 pour 10 coups de référence. Avant, 150 000 fixes ne valaient plus que +2,1 pour
     * une Légende et +0,07 au Prestige X, comme le Sang avant la PR #182.
     */
    public static final int VAULT_CAP_REFERENCE_HITS = 50;

    private int maxVault = MAX_VAULT;

    /** Le Coffre de ce joueur se garde jusqu'à {@link #VAULT_CAP_REFERENCE_HITS} fois son coup de référence {@code referenceHit}. */
    public void setMaxVaultFromReferenceHit(long referenceHit) {
        maxVault = (int) Math.max(MAX_VAULT, Math.min(Integer.MAX_VALUE, referenceHit * VAULT_CAP_REFERENCE_HITS));
        vault = capVault(vault);
    }

    /** @return le Coffre maximum de cette jauge. */
    public int getMaxVault() { return maxVault; }

    /** Ajoute {@code amount} au Coffre, sans dépasser {@link #getMaxVault()}. */
    public void addVault(int amount) { vault = capVault((long) vault + amount); }
    /** @return le contenu du Coffre. */
    public int getVault() { return vault; }
    /** Vide le Coffre. @return son contenu avant d'être vidé */
    public int consumeVault() { int n = vault; vault = 0; return n; }

    private int capVault(long value) { return (int) Math.max(0, Math.min(maxVault, value)); }

    /** Bonne étoile au plus (jauge de Trèfle). */
    public static final int MAX_LUCKY_STAR = 100;
    /** Un Bingo dû à la Bonne étoile (Paire changée en Bingo, As de Trèfle, Étoiles) : valeur des symboles multipliée. */
    public static final int STAR_BINGO_POWER = 20;
    /** Chance au plus (%) que la Bonne étoile change une Paire en Bingo. */
    public static final int MAX_STAR_CHANCE = 50;

    /** Ajoute {@code amount} à la Bonne étoile, sans dépasser {@link #MAX_LUCKY_STAR}. */
    public void addLuckyStar(int amount) { luckyStar = capStar((long) luckyStar + amount); }
    /** @return les points de Bonne étoile. */
    public int getLuckyStar() { return luckyStar; }
    /** @return la chance (%) qu'une Paire devienne un Bingo : 1 par point, {@link #MAX_STAR_CHANCE} au plus. */
    public int getStarChance() { return Math.min(MAX_STAR_CHANCE, luckyStar); }
    /** Vide la Bonne étoile. @return ses points avant d'être vidée */
    public int consumeLuckyStar() { int n = luckyStar; luckyStar = 0; return n; }

    private static int capStar(long value) { return (int) Math.max(0, Math.min(MAX_LUCKY_STAR, value)); }

    /** Multiplie les trois jauges (Lames, Sang, Coffre) par {@code factor} (ex : Pot de Lutin). */
    public void multiplyGauges(int factor) {
        blades *= factor;
        blood   = capBlood((long) blood * factor);
        vault   = capVault((long) vault * factor);
        luckyStar = capStar((long) luckyStar * factor);
    }

    /**
     * Retire {@code percent} % de chaque jauge (Lames, Sang, Coffre), arrondi au-dessus (Dé pipé de l'ennemi).
     *
     * @return le total retiré des trois jauges
     */
    public int drainGauges(int percent) {
        int lostBlades = (int) Math.ceil(blades * percent / 100.0);
        int lostBlood  = (int) Math.ceil(blood * percent / 100.0);
        int lostVault  = (int) Math.ceil(vault * percent / 100.0);
        int lostStar   = (int) Math.ceil(luckyStar * percent / 100.0);
        blades -= lostBlades;
        blood  -= lostBlood;
        vault  -= lostVault;
        luckyStar -= lostStar;
        return lostBlades + lostBlood + lostVault + lostStar;
    }

    /** Le Rouleau interdit de l'ennemi bloque le rouleau {@code reel} au prochain tirage. */
    public void forbidReel(int reel) { forbiddenReel = reel; }

    /** @return le rouleau bloqué au prochain tirage, ou -1 si aucun. */
    public int getForbiddenReel() { return forbiddenReel; }

    /** Rien ne va plus : le rouleau {@code reel} s'arrête sur un symbole vide au prochain tirage. */
    public void voidReel(int reel) { voidReels.add(reel); }

    /** @return les rouleaux bloqués au prochain tirage : le Rouleau interdit et ceux de Rien ne va plus. */
    public Set<Integer> getForbiddenReels() {
        Set<Integer> reels = new TreeSet<>(voidReels);
        if (forbiddenReel >= 0) reels.add(forbiddenReel);
        return reels;
    }

    /** Tirage : les rouleaux de Rien ne va plus le sont pour ce tirage, puis se libèrent. @return ces rouleaux */
    public Set<Integer> takeVoidReels() {
        Set<Integer> reels = new TreeSet<>(voidReels);
        voidReels.clear();
        return reels;
    }

    /** Court-circuit : au prochain tirage, le meilleur rouleau devient le pire. */
    public void addShortCircuit(int count) { shortCircuits += count; }
    /** @return les Courts-circuits du prochain tirage. */
    public int getShortCircuits() { return shortCircuits; }
    /** Tirage : les Courts-circuits valent pour celui-ci. */
    public int takeShortCircuits() { int n = shortCircuits; shortCircuits = 0; return n; }

    /** Avantage de la maison : les gains du prochain tirage baissent. */
    public void addHouseEdge() { houseEdges++; }
    /** @return les Avantages de la maison du prochain tirage. */
    public int getHouseEdges() { return houseEdges; }
    /** Tirage : les Avantages de la maison valent pour celui-ci. */
    public int takeHouseEdges() { int n = houseEdges; houseEdges = 0; return n; }

    /** Les bonus du joueur que le Croupier peut saisir (Astra, 2026-11-23). */
    public enum Seizable { VAULT, BLADES, BLOOD, STAR, COMBOS }

    /** Lames à partir desquelles la jauge compte comme pleine pour la Saisie du Croupier. */
    public static final int SEIZE_FULL_BLADES = 30;

    /**
     * @return à quel point le bonus {@code bonus} est rempli, de 0 à 1 (Coffre, Sang et Bonne étoile sur leur maximum,
     *         Lames sur {@link #SEIZE_FULL_BLADES}) ; 0 pour les combinaisons, qui n'ont pas de jauge
     */
    public double fill(Seizable bonus) {
        return switch (bonus) {
            case VAULT  -> vault / (double) maxVault;
            case BLADES -> Math.min(1.0, blades / (double) SEIZE_FULL_BLADES);
            case BLOOD  -> maxBlood <= 0 ? 0 : blood / (double) maxBlood;
            case STAR   -> luckyStar / (double) MAX_LUCKY_STAR;
            case COMBOS -> 0;
        };
    }

    /**
     * Saisie du Croupier : retire {@code percent} % de la jauge {@code bonus} (arrondi au-dessus), ou, pour les
     * combinaisons, les fait compter à moitié au prochain tour.
     *
     * @return ce qui a été retiré de la jauge (1 pour les combinaisons)
     */
    public int seize(Seizable bonus, int percent) {
        switch (bonus) {
            case VAULT -> { int lost = (int) Math.ceil(vault * percent / 100.0); vault -= lost; return lost; }
            case BLADES -> { int lost = (int) Math.ceil(blades * percent / 100.0); blades -= lost; return lost; }
            case BLOOD -> { int lost = (int) Math.ceil(blood * percent / 100.0); blood -= lost; return lost; }
            case STAR -> { int lost = (int) Math.ceil(luckyStar * percent / 100.0); luckyStar -= lost; return lost; }
            default -> { comboSeizures++; return 1; }
        }
    }

    /** @return le nombre de saisies des combinaisons pour ce tour, remis à 0. */
    public int takeComboSeizures() { int n = comboSeizures; comboSeizures = 0; return n; }

    /** Éboulement : {@code cards} cartes de moins à la prochaine pioche. */
    public void addRockfall(int cards) { rockfalls += cards; }
    /** @return les cartes de moins à la prochaine pioche. */
    public int getRockfalls() { return rockfalls; }
    /** Pioche : l'Éboulement vaut pour celle-ci. */
    public int takeRockfalls() { int n = rockfalls; rockfalls = 0; return n; }

    /** Berceuse : les {@code cards} premières cartes jouées au prochain tour s'endorment. */
    public void addLullaby(int cards) { lullabies += cards; }
    /** @return les cartes qui s'endormiront au prochain tour. */
    public int getLullabies() { return lullabies; }
    /** Pioche : les Berceuses valent pour ce tour. */
    public int takeLullabies() { int n = lullabies; lullabies = 0; return n; }

    /** Malédiction : {@code cards} des meilleures cartes piochées au prochain tour retourneront sous la pioche. */
    public void addMalediction(int cards) { maledictions += cards; }
    /** @return les cartes que la Malédiction renverra sous la pioche au prochain tour. */
    public int getMaledictions() { return maledictions; }
    /** Pioche : les Malédictions valent pour celle-ci. */
    public int takeMaledictions() { int n = maledictions; maledictions = 0; return n; }

    /** Vertige : le joueur jouera {@code cards} carte(s) de moins à son prochain tour. */
    public void addVertigo(int cards) { vertigos += cards; }
    /** @return les cartes jouées en moins au prochain tour (Vertige). */
    public int getVertigos() { return vertigos; }
    /** Pioche : les Vertiges valent pour ce tour. @return les cartes jouées en moins ce tour */
    public int takeVertigos() { dizzy = vertigos; vertigos = 0; return dizzy; }
    /** @return les cartes jouées en moins ce tour, à cause du Vertige. */
    public int getDizzy() { return dizzy; }

    /** Fils : {@code cards} des plus faibles cartes de la main seront jouées d'office au prochain tour. */
    public void addStrings(int cards) { strings += cards; }
    /** @return les cartes que les Fils feront jouer d'office au prochain tour. */
    public int getStrings() { return strings; }
    /** Pioche : les Fils valent pour ce tour. */
    public int takeStrings() { int n = strings; strings = 0; return n; }

    /** Scellé : {@code plays} cartes de moins à jouer au prochain tour. */
    public void addSeals(int plays) { seals += plays; }
    /** @return les cartes de moins à jouer au prochain tour (Scellé). */
    public int getSeals() { return seals; }
    /** Début du tour : les Scellés valent pour ce tour. @return les cartes de moins */
    public int takeSeals() { int n = seals; seals = 0; return n; }

    /** Aspiration : la règle {@code rule} menace un rouleau au prochain tirage. */
    public void addAspiration(fr.astratime.lucky.entities.enemy.AspirationRule rule) { aspirations.add(rule); }
    /** @return les règles des Aspirations du prochain tirage (le panneau de la Machine les montre). */
    public List<fr.astratime.lucky.entities.enemy.AspirationRule> getAspirations() { return List.copyOf(aspirations); }
    /** Tirage : les Aspirations valent pour celui-ci. */
    public List<fr.astratime.lucky.entities.enemy.AspirationRule> takeAspirations() {
        List<fr.astratime.lucky.entities.enemy.AspirationRule> rules = List.copyOf(aspirations);
        aspirations.clear();
        return rules;
    }

    /** Tirage : le rouleau bloqué l'est pour ce tirage, puis se libère. @return ce rouleau, ou -1 */
    public int takeForbiddenReel() {
        int reel = forbiddenReel;
        forbiddenReel = -1;
        return reel;
    }

    /** Coffre-fort : {@code amount} gains reviennent à la fin du {@code turns}-ième tour, celui-ci compris. */
    public void addSafe(double amount, int turns) { safes.add(new double[] {amount, turns}); }

    /** @return les Coffres-forts fermés : pour chacun, ses gains et ses tours restants. */
    public List<double[]> getSafes() {
        List<double[]> copy = new ArrayList<>();
        safes.forEach(safe -> copy.add(safe.clone()));
        return copy;
    }

    /**
     * Fin du tour, avant {@link #endTurn()} : ouvre les Coffres-forts arrivés à
     * leur dernier tour, ou tous si {@code all} (ennemi vaincu).
     *
     * @return les gains rendus
     */
    public double openSafes(boolean all) {
        double total = 0;
        for (Iterator<double[]> it = safes.iterator(); it.hasNext(); ) {
            double[] safe = it.next();
            if (all || safe[1] <= 1) {
                total = BigNumber.add(total, safe[0]);
                it.remove();
            }
        }
        return total;
    }

    /** Veine d'or : les gains sont multipliés pendant les {@code turns} prochains tirages (prolonge si elle l'est déjà). */
    public void addGoldVein(int turns) { goldVeinTurns = Math.max(goldVeinTurns, turns); }
    /** @return les tirages restants sous la Veine d'or (0 si inactive). */
    public int getGoldVeinTurns() { return goldVeinTurns; }

    /** Bulle d'air : la règle du lieu ne joue pas pendant les {@code turns} prochains tours, celui-ci compris. */
    public void addBubble(int turns) { bubbleTurns = Math.max(bubbleTurns, turns); }
    /** @return les tours restants sous la Bulle d'air (0 si inactive). */
    public int getBubbleTurns() { return bubbleTurns; }

    /** Grignotage : une carte de plus sera rongée à la prochaine pioche. */
    /** Machine abandonnée : {@code symbol} sort 2 fois plus souvent jusqu'à la fin du combat. */
    public void setFavoredSymbol(Symbol symbol) { favoredSymbol = symbol; }

    /** @return le symbole favorisé par la Machine abandonnée, ou {@code null}. */
    public Symbol getFavoredSymbol() { return favoredSymbol; }

    /** Table truquée : le rouleau {@code reel} affiche {@code symbol} pendant les {@code turns} prochains tirages. */
    public void rig(int reel, Symbol symbol, int turns) {
        riggedReel = reel;
        riggedSymbol = symbol;
        riggedTurns = turns;
    }
    /** @return le rouleau truqué par le Croupier, ou {@code -1} si la table n'est pas truquée. */
    public int getRiggedReel() { return riggedTurns > 0 ? riggedReel : -1; }
    /** @return le symbole imposé au rouleau truqué ({@code null} : aucun). */
    public Symbol getRiggedSymbol() { return riggedTurns > 0 ? riggedSymbol : null; }
    /** @return les tirages restants sur la table truquée (0 : elle ne l'est pas). */
    public int getRiggedTurns() { return riggedTurns; }

    /** Gel : le rouleau {@code reel} gardera le symbole du dernier tirage pendant les {@code turns} prochains tirages. */
    public void freeze(int reel, int turns) {
        if (frozenTurns == 0) frozenReels.clear();
        frozenReels.add(reel);
        frozenTurns = Math.max(frozenTurns, turns);
    }
    /** @return les rouleaux gelés (vide si aucun). */
    public java.util.Set<Integer> getFrozenReels() {
        return frozenTurns > 0 ? java.util.Collections.unmodifiableSet(frozenReels) : java.util.Set.of();
    }

    public void addNibble() { nibbles++; }
    /** @return les cartes qui seront rongées à la prochaine pioche. */
    public int getNibbles() { return nibbles; }
    /** Pioche : les cartes à ronger le sont. @return leur nombre */
    public int takeNibbles() { int n = nibbles; nibbles = 0; return n; }

    /** Aveuglement : une carte de plus sera cachée dans la prochaine main. */
    public void blind() { blind(1); }

    /** Aveuglement : {@code cards} cartes de plus cachées dans la prochaine main (Lanterne de l'ennemi : 2). Ils se cumulent. */
    public void blind(int cards) { blindCards += Math.max(0, cards); }
    /** @return {@code true} si des cartes de la prochaine main seront cachées. */
    public boolean isBlind() { return blindCards > 0; }
    /** @return le nombre de cartes de la prochaine main qui seront cachées (Aveuglements cumulés). */
    public int getBlindCards() { return blindCards; }
    /** Pioche : les Aveuglements valent pour cette main. @return le nombre de cartes à cacher */
    public int takeBlind() { int n = blindCards; blindCards = 0; return n; }

    /** Chant : une carte de plus sera jouée d'office au prochain tour. */
    public void addSong() { songs++; }
    /** @return les cartes qui seront jouées d'office au prochain tour. */
    public int getSongs() { return songs; }
    /** Pioche : les cartes à jouer d'office le sont. @return leur nombre */
    public int takeSongs() { int n = songs; songs = 0; return n; }

    /** Ivresse : un rouleau de plus tournera deux fois au prochain tirage. */
    public void addDrunk() { drunk++; }
    /** @return les rouleaux qui tourneront deux fois au prochain tirage. */
    public int getDrunk() { return drunk; }
    /** Tirage : l'Ivresse vaut pour celui-ci. @return le nombre de rouleaux qui tournent deux fois */
    public int takeDrunk() { int n = drunk; drunk = 0; return n; }

    /** Pépite : au prochain tirage, les symboles de gain ne rapportent rien. */
    public void addNugget() { addNugget(1); }

    /** Pépite : les {@code draws} prochains tirages du joueur ne rapportent rien (Tamis noir : 2). */
    public void addNugget(int draws) { nuggetDraws = Math.max(nuggetDraws, draws); }
    /** @return {@code true} si les symboles de gain ne rapporteront rien au prochain tirage. */
    public boolean hasNugget() { return nuggetDraws > 0; }
    /** Tirage : la Pépite vaut pour celui-ci. @return {@code true} si elle était active */
    public boolean takeNugget() {
        if (nuggetDraws <= 0) return false;
        nuggetDraws--;
        return true;
    }

    /** Fausse monnaie : {@code amount} gains de plus deviennent faux. */
    public void addFakeGains(double amount) { fakeGains += Math.max(0, amount); }

    /** @return les gains faux, qui disparaîtront au prochain tirage. */
    public double getFakeGains() { return fakeGains; }

    /** Des gains sont perdus ou dépensés : la Fausse monnaie part la première. */
    public void spendFakeGains(double amount) { fakeGains = Math.max(0, fakeGains - Math.max(0, amount)); }

    /** Tirage : la Fausse monnaie qui reste disparaît. @return les gains faux à retirer */
    public double takeFakeGains() {
        double fake = fakeGains;
        fakeGains = 0;
        return fake;
    }

    /** Taxe : une Taxe de plus sur chaque carte du prochain tour. */
    public void addTax() { addTax(1); }

    /** Taxe : sur chaque carte des {@code turns} prochains tours (Redressement : 2). */
    public void addTax(int turns) {
        taxes++;
        if (turns >= 2) laterTaxes++;
    }

    /** @return les Taxes en attente pour le prochain tour. */
    public int getTaxes() { return taxes; }

    /** Début du tour : les Taxes valent pour ce tour. @return leur nombre */
    public int takeTaxes() {
        int taken = taxes;
        taxes = laterTaxes;
        laterTaxes = 0;
        return taken;
    }

    /** Nouvelle règle : {@code rule} vaut pour les {@code turns} prochains tirages. */
    public void setHouseRule(HouseRule rule, int turns) {
        houseRule      = rule;
        houseRuleTurns = turns;
    }

    /** @return la règle changée par le Directeur des Jeux, ou {@code null}. */
    public HouseRule getHouseRule() { return houseRuleTurns > 0 ? houseRule : null; }

    /** @return les tirages restants sous la règle changée. */
    public int getHouseRuleTurns() { return houseRuleTurns; }

    /** Tirage : la règle changée vaut pour ce tirage. @return la règle, ou {@code null} */
    public HouseRule useHouseRule() {
        if (houseRuleTurns <= 0) return null;
        houseRuleTurns--;
        return houseRule;
    }

    /** Piège à rats : le prochain mauvais sort de l'ennemi sur la main est annulé. */
    public void addTrap() { traps++; }
    /** @return les Pièges à rats posés. */
    public int getTraps() { return traps; }
    /** Un mauvais sort tombe : un Piège à rats l'annule s'il y en a un. @return {@code true} si annulé */
    public boolean useTrap() {
        if (traps <= 0) return false;
        traps--;
        return true;
    }

    /** Lanterne : la main ne peut plus être cachée pendant les {@code draws} prochaines pioches. */
    public void addLantern(int draws) { lanternDraws = Math.max(lanternDraws, draws); }
    /** @return les pioches restantes sous la Lanterne. */
    public int getLanternDraws() { return lanternDraws; }
    /** Pioche : la Lanterne éclaire celle-ci. @return {@code true} si elle était allumée */
    public boolean useLantern() {
        if (lanternDraws <= 0) return false;
        lanternDraws--;
        return true;
    }

    /** Bouchons d'oreille : le Chant n'a plus d'effet pendant les {@code draws} prochaines pioches. */
    public void addEarplugs(int draws) { earplugDraws = Math.max(earplugDraws, draws); }
    /** @return les pioches restantes avec les Bouchons d'oreille. */
    public int getEarplugDraws() { return earplugDraws; }
    /** Pioche : les Bouchons valent pour celle-ci. @return {@code true} s'ils étaient mis */
    public boolean useEarplugs() {
        if (earplugDraws <= 0) return false;
        earplugDraws--;
        return true;
    }

    /** Étai : le Forage ne perce plus le bouclier pendant {@code turns} tours, celui-ci compris. */
    public void addProp(int turns) { propTurns = Math.max(propTurns, turns); }
    /** @return les tours restants sous l'Étai. */
    public int getPropTurns() { return propTurns; }

    /** Lampe à carbure : le prochain coup de grisou est évité. */
    public void addLamp() { lamps++; }
    /** @return les Lampes à carbure allumées. */
    public int getLamps() { return lamps; }
    /** Coup de grisou : une Lampe l'évite s'il y en a une. @return {@code true} si évité */
    public boolean useLamp() {
        if (lamps <= 0) return false;
        lamps--;
        return true;
    }

    /** Cage à requin : l'ennemi ne peut rien prendre aux gains pendant {@code turns} tours, celui-ci compris. */
    public void addCage(int turns) { cageTurns = Math.max(cageTurns, turns); }
    /** @return les tours restants dans la Cage à requin. */
    public int getCageTurns() { return cageTurns; }

    /** Ancre : la marée haute ne retire plus d'attaque pendant {@code turns} tours, celui-ci compris. */
    public void addAnchor(int turns) { anchorTurns = Math.max(anchorTurns, turns); }
    /** @return les tours restants sous l'Ancre. */
    public int getAnchorTurns() { return anchorTurns; }

    /** Trempe : l'attaque gagne {@code percent} % tout de suite, puis autant à chaque tour, jusqu'à la fin du combat. */
    public void addTemper(int percent) {
        temperCards += percent;
        temperPercent += percent;
    }
    /** @return le bonus d'attaque de la Trempe, en % (0 si aucune). */
    public int getTemperPercent() { return temperPercent; }

    /** Cocktail des abysses : {@code plays} cartes jouables en plus, ce tour seulement. */
    public void addBonusPlays(int plays) { bonusPlays += plays; }
    /** @return les cartes jouables en plus ce tour (Cocktail des abysses). */
    public int getBonusPlays() { return bonusPlays; }

    /** Filon : soigne {@code percent} % des PV max à la fin du prochain tour de l'ennemi. */
    public void addPendingHeal(int percent) { pendingHealPercent += Math.max(0, percent); }
    /** @return le soin du Filon en attente, en % des PV max. */
    public int getPendingHeal() { return pendingHealPercent; }
    /** Fin du tour de l'ennemi : le soin du Filon vaut pour celui-ci. @return son % des PV max */
    public int takePendingHeal() { int n = pendingHealPercent; pendingHealPercent = 0; return n; }

    /** @return ce que retiennent la Tirelire, l'Ancre, le Roi démon et l'Apôtre de la Chance. */
    public ReelGauges getReelGauges() { return reelGauges; }

    /** @return ce que retiennent les archétypes Cour royale, Revenant et Horloger. */
    public CourtAndClock getCourtAndClock() { return courtAndClock; }

    /** @return l'état des cartes à usure (Bougie, Graine) pendant ce combat */
    public WearCards getWearCards() { return wearCards; }

    /** Retient les symboles arrêtés sur les rouleaux à ce tirage (Rouleau retenu, Mémoire de la machine). */
    public void setLastDrawn(Symbol[] drawn) { lastDrawn = drawn == null ? null : drawn.clone(); }
    /** @return les symboles du dernier tirage, Jokers compris, ou {@code null} s'il n'y en a pas encore eu. */
    public Symbol[] getLastDrawn() { return lastDrawn == null ? null : lastDrawn.clone(); }

    /** Bout de l'arc-en-ciel : la carte {@code cardId} sera glissée dans la pioche après ce tirage. */
    public void addDeckCard(String cardId) { deckCards.add(cardId); }
    /** @return les cartes à glisser dans la pioche, par id, et les oublie. */
    public List<String> takeDeckCards() {
        List<String> taken = List.copyOf(deckCards);
        deckCards.clear();
        return taken;
    }

    /** Rire du Joker : {@code count} cartes de plus à la prochaine pioche. */
    public void addNextDraws(int count) { nextDraws += count; }
    /** @return les cartes de plus à la prochaine pioche. */
    public int getNextDraws() { return nextDraws; }
    /** Pioche : les cartes en plus valent pour celle-ci. @return leur nombre */
    public int takeNextDraws() { int n = nextDraws; nextDraws = 0; return n; }

    /** Chapeau du Lutin : pendant {@code turns} tirages, chaque coup rapporte {@code percent} % d'un coût de tirage. */
    public void addHat(int turns, int percent) {
        hatTurns   = Math.max(hatTurns, turns);
        hatPercent = Math.max(hatPercent, percent);
    }
    /** @return les tirages restants sous le Chapeau du Lutin (0 : inactif). */
    public int getHatTurns() { return hatTurns; }
    /** @return ce que rapporte chaque coup sous le Chapeau du Lutin, en % d'un coût de tirage (0 : inactif). */
    public int getHatPercent() { return hatTurns > 0 ? hatPercent : 0; }

    /** Diable en boîte : {@code amount} Joker de plus jusqu'à la fin du combat, {@code max} au plus. @return le Joker ajouté */
    public int addJokerBox(int amount, int max) {
        int before = jokerBox;
        jokerBox = Math.max(jokerBox, Math.min(max, jokerBox + amount));
        return jokerBox - before;
    }
    /** @return le Joker en plus du Diable en boîte, à chaque tirage du combat. */
    public int getJokerBox() { return jokerBox; }

    /**
     * Magot du dragon : pendant {@code turns} tirages, chaque coup qui touche rapporte {@code spins}
     * coûts de tirage et {@code step} % d'attaque ({@code max} % au plus).
     */
    public void addHoard(int turns, int spins, int step, int max) {
        hoardTurns = Math.max(hoardTurns, turns);
        hoardSpins = Math.max(hoardSpins, spins);
        hoardStep  = Math.max(hoardStep, step);
        hoardMax   = Math.max(hoardMax, max);
    }
    /** @return les tirages restants du Magot du dragon (0 : inactif). */
    public int getHoardTurns() { return hoardTurns; }
    /** @return les gains du Magot du dragon par coup, en coûts de tirage (0 : inactif). */
    public int getHoardSpins() { return hoardTurns > 0 ? hoardSpins : 0; }
    /** @return l'attaque en plus gagnée avec le Magot du dragon, en %. */
    public int getHoardPercent() { return hoardTurns > 0 ? hoardPercent : 0; }
    /** Magot du dragon : {@code hits} coups ont touché. @return l'attaque en plus, en % */
    public int growHoard(int hits) {
        hoardPercent = Math.min(hoardMax, hoardPercent + hits * hoardStep);
        return hoardPercent;
    }

    /** Rente viagère : pendant {@code turns} tours, {@code claims} Créances et {@code spins} coûts de tirage de gains. */
    public void addAnnuity(int turns, int claims, int spins) {
        annuityTurns  = Math.max(annuityTurns, turns);
        annuityClaims = Math.max(annuityClaims, claims);
        annuitySpins  = Math.max(annuitySpins, spins);
    }
    /** @return les tours restants de la Rente viagère (0 : inactive). */
    public int getAnnuityTurns() { return annuityTurns; }
    /** @return les gains de la Rente viagère à chaque tour, en coûts de tirage. */
    public int getAnnuitySpins() { return annuitySpins; }
    /**
     * Début d'un tirage : la Rente viagère paie ce tour-ci.
     *
     * @return {Créances posées, gains en coûts de tirage}, ou {@code null} si elle est inactive
     */
    public int[] takeAnnuity() {
        if (annuityTurns <= 0) return null;
        int[] paid = {annuityClaims, annuitySpins};
        if (--annuityTurns == 0) {
            annuityClaims = 0;
            annuitySpins  = 0;
        }
        return paid;
    }

    /**
     * Martingale : après un tirage sans paire où elle est jouée, un tirage raté de
     * plus (au plus {@link #MAX_MARTINGALE}) ; sinon la série retombe à 0.
     *
     * @param played       {@code true} si une Martingale a été jouée à ce tirage
     * @param pair         {@code true} si ce tirage a fait une paire
     * @param attackPercent attaque en plus par tirage raté, au tirage suivant
     * @param pairPercent   chance de paire en plus par tirage raté, au tirage suivant
     */
    public void updateMartingale(boolean played, boolean pair, int attackPercent, int pairPercent) {
        if (played && !pair) {
            martingale       = Math.min(MAX_MARTINGALE, martingale + 1);
            martingaleAttack = Math.max(martingaleAttack, attackPercent);
            martingalePair   = Math.max(martingalePair, pairPercent);
        } else {
            martingale = martingaleAttack = martingalePair = 0;
        }
    }
    /** @return les tirages ratés d'affilée sous la Martingale (0 : aucun bonus au prochain tirage). */
    public int getMartingale() { return martingale; }
    /** @return l'attaque en plus de la Martingale au prochain tirage, en %. */
    public int getMartingaleAttack() { return martingale * martingaleAttack; }
    /** @return la chance de paire en plus de la Martingale au prochain tirage, en %. */
    public int getMartingalePair() { return martingale * martingalePair; }

    /** Jonglage : {@code cards} cartes de la prochaine main repartent. */
    public void addJuggle(int cards) { juggles += cards; }
    public int getJuggles() { return juggles; }
    public int takeJuggles() { int n = juggles; juggles = 0; return n; }

    /** Frayeur : le prochain tirage donne moins d'attaque ({@code max} Frayeurs au plus). */
    public void addScare(int count, int max) { scares = Math.min(max, scares + count); }
    public int getScares() { return scares; }
    public int takeScares() { int n = scares; scares = 0; return n; }

    /** Tunnel : un rouleau du prochain tirage prend un symbole au hasard. */
    public void addTunnel(int count) { tunnels += count; }
    public int getTunnels() { return tunnels; }
    public int takeTunnels() { int n = tunnels; tunnels = 0; return n; }

    /** Tourniquet : le meilleur rouleau du prochain tirage est relancé. */
    public void addTurnstile(int count) { turnstiles += count; }
    public int getTurnstiles() { return turnstiles; }
    public int takeTurnstiles() { int n = turnstiles; turnstiles = 0; return n; }

    /** Lot truqué : les {@code draws} prochains tirages avec une Paire ne rapportent rien. */
    public void addRiggedPrize(int draws) { riggedPrizes = Math.max(riggedPrizes, draws); }
    public int getRiggedPrizes() { return riggedPrizes; }
    public boolean takeRiggedPrize() {
        if (riggedPrizes <= 0) return false;
        riggedPrizes--;
        return true;
    }

    /** Jeu truqué : sans Paire ni Bingo au prochain tirage, les dégâts sont divisés par {@code divisor}. */
    public void addRiggedGame(int divisor) { riggedGame = Math.max(riggedGame, divisor); }
    public int getRiggedGame() { return riggedGame; }
    public int takeRiggedGame() { int n = riggedGame; riggedGame = 0; return n; }

    /** Péage : le prochain tirage coûte {@code spins} tirages de plus. */
    public void addToll(int spins) { tolls += spins; }
    public int getTolls() { return tolls; }
    public int takeTolls() { int n = tolls; tolls = 0; return n; }

    /** Lettre de change : {@code count} Créances de plus sur le joueur, {@code max} au plus. @return celles posées */
    public int addBills(int count, int max) {
        int before = bills;
        bills = Math.min(max, bills + count);
        return bills - before;
    }
    public int getBills() { return bills; }
    /** Trèfles joués : chacun retire une Créance. @return celles retirées */
    public int payBills(int count) {
        int paid = Math.min(bills, Math.max(0, count));
        bills -= paid;
        return paid;
    }

    /** Venin : un de plus pour {@code turns} tours ({@code max} Venins au plus, le plus court est remplacé). */
    public void addVenom(int turns, int max) {
        if (venoms.size() >= max) venoms.remove(venoms.indexOf(Collections.min(venoms)));
        venoms.add(turns);
    }
    public int getVenoms() { return venoms.size(); }
    /** Un tour de Venin passe. @return les Venins qui ont mordu ce tour */
    public int tickVenoms() {
        int active = venoms.size();
        venoms.replaceAll(turns -> turns - 1);
        venoms.removeIf(turns -> turns <= 0);
        return active;
    }

    /** Fin d'un tirage : chaque symbole retiré se rapproche de son retour, la Corruption et Dans la manche de leur fin. */
    public void endTurn() {
        removedSymbols.replaceAll((symbol, turns) -> turns - 1);
        removedSymbols.values().removeIf(turns -> turns <= 0);
        if (corruptionTurns > 0) corruptionTurns--;
        if (extraPlaysTurns > 0 && --extraPlaysTurns == 0) extraPlays = 0;
        safes.forEach(safe -> safe[1]--);
        if (goldVeinTurns > 0) goldVeinTurns--;
        if (bubbleTurns > 0) bubbleTurns--;
        if (riggedTurns > 0) riggedTurns--;
        if (frozenTurns > 0 && --frozenTurns == 0) frozenReels.clear();
        if (propTurns > 0) propTurns--;
        if (cageTurns > 0) cageTurns--;
        if (anchorTurns > 0) anchorTurns--;
        temperPercent += temperCards; // la Trempe durcit l'épée à chaque tour
        bonusPlays = 0;
        reelGauges.endTurn();
        if (hatTurns > 0 && --hatTurns == 0) hatPercent = 0;
        if (hoardTurns > 0 && --hoardTurns == 0) hoardPercent = 0;
    }

    /** @return {@code true} si aucun effet n'est actif et les jauges sont vides. */
    public boolean isEmpty() {
        return removedSymbols.isEmpty() && gainBonus == 0f && corruptionTurns == 0 && extraPlaysTurns == 0
            && blades == 0 && blood == 0 && vault == 0 && luckyStar == 0 && safes.isEmpty() && goldVeinTurns == 0 && bubbleTurns == 0
            && nibbles == 0 && favoredSymbol == null && riggedTurns == 0 && frozenTurns == 0 && blindCards == 0 && songs == 0 && drunk == 0 && nuggetDraws == 0
            && fakeGains == 0 && taxes == 0 && laterTaxes == 0 && houseRuleTurns == 0
            && traps == 0 && lanternDraws == 0 && earplugDraws == 0 && propTurns == 0 && lamps == 0
            && cageTurns == 0 && anchorTurns == 0 && temperPercent == 0 && bonusPlays == 0
            && voidReels.isEmpty() && shortCircuits == 0 && houseEdges == 0 && comboSeizures == 0 && rockfalls == 0 && lullabies == 0 && maledictions == 0 && vertigos == 0 && dizzy == 0 && strings == 0 && seals == 0 && aspirations.isEmpty()
            && nextDraws == 0 && hatTurns == 0 && jokerBox == 0 && hoardTurns == 0 && annuityTurns == 0 && martingale == 0
            && juggles == 0 && scares == 0 && tunnels == 0 && turnstiles == 0 && riggedPrizes == 0 && riggedGame == 0
            && tolls == 0 && bills == 0 && venoms.isEmpty() && reelGauges.isEmpty()
            && courtAndClock.isEmpty() && wearCards.isEmpty();
    }
}
