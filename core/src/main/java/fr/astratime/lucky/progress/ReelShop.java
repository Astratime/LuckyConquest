package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.exploration.Place;
import fr.astratime.lucky.i18n.Lang;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rouleaux vendus à la boutique (onglet « Rouleau ») et leur prix, en pièces.
 * Un rouleau acheté peut ensuite entrer dans la machine du joueur, à la Table
 * du croupier. Les 11 rouleaux classiques sont possédés dès le départ.
 */
public final class ReelShop {

    private static final Map<Symbol, Long> PRICES = new LinkedHashMap<>();

    /**
     * Rouleaux réservés à l'Exploration difficile (Astra, 2026-11-23) : le lieu à vider en difficile avant de pouvoir
     * les acheter. Leur prix suit les pièces d'une descente difficile, pas celles du mode normal.
     */
    private static final Map<Symbol, Place> HARD_GATES = new EnumMap<>(Symbol.class);

    static {
        // Prix selon la note de force (Astra, 2026-11-05), recalés au simulateur le 2026-11-23 après les 10 lieux :
        // ~20 descentes du joueur moyen du rang de la note (4 Flambeur = 300 M, 5 Habitué = 700 M, 6 Requin = 4 Md,
        // 7 Gros bonnet = 11 Md, 8 Magnat = 130 Md), voir analyses/prix_boutique_2026-11-23/
        PRICES.put(Symbol.HORSESHOE,     300_000_000L);
        PRICES.put(Symbol.ECU,           300_000_000L);
        PRICES.put(Symbol.PIGGY_BANK,    300_000_000L);
        PRICES.put(Symbol.HEART,         700_000_000L);
        PRICES.put(Symbol.SPIKED_SHIELD, 700_000_000L);
        PRICES.put(Symbol.FANGS,         4_000_000_000L);
        PRICES.put(Symbol.DIE,           4_000_000_000L);
        PRICES.put(Symbol.MOON,          4_000_000_000L);
        PRICES.put(Symbol.STAR,          4_000_000_000L);
        PRICES.put(Symbol.SCYTHE,        4_000_000_000L);
        PRICES.put(Symbol.SWORD,         11_000_000_000L);
        PRICES.put(Symbol.CROWN,         11_000_000_000L);
        PRICES.put(Symbol.BOMB,          130_000_000_000L);
        // Réservés au difficile (2026-11-23) : le Rapide de Minuit vidé en difficile, ~20 à 30 descentes difficiles.
        PRICES.put(Symbol.DEMON_KING,    20_000_000_000_000L);
        PRICES.put(Symbol.LUCK_APOSTLE,  20_000_000_000_000L);
        HARD_GATES.put(Symbol.DEMON_KING,   Place.RAPIDE);
        HARD_GATES.put(Symbol.LUCK_APOSTLE, Place.RAPIDE);
    }

    /** @return le lieu à vider en Exploration difficile avant d'acheter {@code symbol}, ou {@code null} s'il est libre. */
    public static Place getHardGate(Symbol symbol) { return HARD_GATES.get(symbol); }

    /** @return les rouleaux en vente et leur prix, dans l'ordre d'affichage. */
    public static Map<Symbol, Long> getPrices() { return Collections.unmodifiableMap(PRICES); }

    /**
     * @return la description d'un rouleau, en phrases courtes, pour la boutique
     *         et la Table du croupier
     */
    public static String describe(Symbol symbol) {
        return switch (symbol) {
            case DOUBLE_BAR    -> Lang.t("Attaque 20.");
            case CHERRY        -> Lang.t("Attaque 15.");
            case SEVEN         -> Lang.t("Attaque 30.");
            case BAR           -> Lang.t("Attaque 10.");
            case GRAPE         -> Lang.t("Bouclier 8.");
            case BELL          -> Lang.t("Gains 12.");
            case DIAMOND       -> Lang.t("Bouclier 20.");
            case TRIPLE_CHERRY -> Lang.t("Attaque 45.");
            case TRIPLE_SEVEN  -> Lang.t("Attaque 90.");
            case GOLD_BAR      -> Lang.t("Gains 12,5.");
            case WATERMELON    -> Lang.t("Gains 4.");
            case HORSESHOE     -> Lang.t("Gains 20.");
            case ECU           -> Lang.t("Bouclier 40.");
            case SWORD         -> Lang.t("Attaque 70. Ignore la défense.");
            case HEART         -> Lang.t("Soigne 10 % des PV max. Le surplus remplit le Sang.");
            case DIE           -> Lang.t("Attaque de 1 à 250, au hasard.");
            case STAR          -> Lang.t("Attaque 30. Bouclier 30. Gains 15.");
            case BOMB          -> Lang.t("Attaque 200. Tu perds 5 % de tes PV max.");
            case CROWN         -> Lang.t("Gains 50.");
            case NUGGET        -> Lang.t("Attaque 40. Gains 30. Gagné en vidant les Mines d'Or.");
            case FANGS         -> Lang.t("Attaque 50. Drain de vie 30 % : enlever 10 % des PV de l'ennemi te soigne de 30 % de tes PV max. Le surplus remplit le Sang.");
            case PIGGY_BANK    -> Lang.t("Gains 5, puis +5 à chaque sortie du combat (5, 10, 15...).");
            case SPIKED_SHIELD -> Lang.t("Bouclier 25. Attaque égale à la moitié de ton bouclier.");
            case SCYTHE        -> Lang.t("Attaque 60. Dégâts x2 si l'ennemi a moins de 30 % de ses PV.");
            case MOON          -> Lang.t("Attaque 40, +1 % par % de PV perdus (jusqu'à x2).");
            case DEMON_KING    -> Lang.t("Attaque 100. Bouclier 100. Gains 50. Démonisation +1. À 6 : invincible jusqu'à "
                + "la fin du tour suivant, dont le tirage est un Bingo de Descente aux enfers : chaque rouleau donne un "
                + "effet au hasard (1000 d'attaque et vampirisme ; bouclier 3000 et renvoi ; ou 100 gains et l'ennemi "
                + "affaibli : attaques -50 % et 2 cartes au plus à son prochain tour).");
            case LUCK_APOSTLE  -> Lang.t("Attaque 100. Bouclier 100. Gains 50. Ange chanceux +1. À 6 : invincible "
                + "jusqu'à la fin du tour suivant, dont le tirage est un Bingo de Lumière du bingo.");
            case TICKET        -> Lang.t("Gains de 0 à 75, au hasard. Gagné en vidant la Fête foraine.");
            case ANCHOR        -> Lang.t("Bouclier 35, gardé un tour de plus. Gagné en vidant le Port des Contrebandiers.");
            case GOLD_CHIP     -> Lang.t("Gains 25, x2 si un autre symbole de gains sort avec lui. Gagné en vidant le "
                + "Casino Englouti.");
            case FLAME         -> Lang.t("Attaque 80. Brûlure : l'ennemi perd 2 % de ses PV max à ses 2 prochains tours. "
                + "Gagné en vidant le Désert de Braise.");
            case SPECTRE       -> Lang.t("Attaque 60. La moitié de son coup traverse la défense de l'ennemi. "
                + "Gagné en vidant le Manoir hanté.");
            case STEAM         -> Lang.t("Attaque 50, +25 % à chaque tirage d'affilée où elle sort (x2 au plus), "
                + "retombe sans elle. Gagné en vidant le Rapide de Minuit.");
            case SNOWFLAKE     -> Lang.t("Bouclier 40, dont la moitié gèle et revient au tour suivant. "
                + "Gagné en vidant le Palace des Neiges.");
            case GONG          -> Lang.t("Attaque 60. Une fois sur quatre, il étourdit un rouleau de l'ennemi : il ne tourne "
                + "pas à son prochain tirage. Gagné en vidant le Temple du Destin.");
            case PEAK          -> Lang.t("Attaque 150. Bouclier 150. Gains 75. Gagné au palier de l'étage 10 du mode sans fin.");
            case LIGHTNING     -> Lang.t("Attaque 300. Ignore la défense. Gagnée au palier de l'étage 25 du mode sans fin.");
            case THUNDER       -> Lang.t("Attaque 500. Une fois sur deux, il étourdit un rouleau de l'ennemi : il ne tourne "
                + "pas à son prochain tirage. Gagné au palier de l'étage 40 du mode sans fin.");
            case SUMMIT        -> Lang.t("Attaque 400. Bouclier 400. Gains 200. Gagné au palier de l'étage 50 du mode sans fin.");
            case DESCENT       -> Lang.t("Bingo du Roi démon. Au hasard : attaque 1000 et vampirisme. Ou bouclier 3000 "
                + "et 30 % de ses PV max renvoyés. Ou gains 100, et l'ennemi frappe -50 % et joue 2 cartes.");
            case BINGO_LIGHT   -> Lang.t("Bingo de l'Apôtre de la Chance. Au hasard : attaque et bouclier 800. Ou bouclier "
                + "3000 qui te soigne et rend ses coups. Ou gains 200, 8 cartes, et l'ennemi est illuminé : ses rouleaux peuvent devenir Lumière et lui coûter des PV.");
            case JOKER         -> Lang.t("Compte comme n'importe quel symbole.");
        };
    }

    private ReelShop() { }
}
