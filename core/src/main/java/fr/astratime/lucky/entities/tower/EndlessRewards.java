package fr.astratime.lucky.entities.tower;

import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.i18n.Lang;

import java.util.ArrayList;
import java.util.List;

/**
 * Récompenses des paliers du mode sans fin (Astra, 2026-12-02 : donner envie de monter le plus haut possible).
 * Chaque étage de boss gagné ({@link EndlessRun#BOSS_EVERY}) est un palier : une nouvelle montée peut repartir
 * juste après lui. Les dix premiers paliers donnent chacun, une seule fois, une carte ou un rouleau bien plus forts
 * que ceux de la boutique ; ils ne se vendent pas.
 */
public final class EndlessRewards {

    /**
     * Une récompense : la carte {@code cardId} ou le rouleau {@code reel} (l'un des deux), gagnée au premier
     * passage de l'étage {@code floor}.
     */
    public record Reward(int floor, String cardId, String cardName, Symbol reel) {
        /** @return {@code true} pour un rouleau, {@code false} pour une carte. */
        public boolean isReel() { return reel != null; }

        /** @return le nom affiché de la récompense, traduit : celui de la carte, ou celui du rouleau. */
        public String displayName() { return isReel() ? reel.getDisplayName() : Lang.t(cardName); }
    }

    private static final List<Reward> REWARDS = List.of(
        card(5,  "air_des_cimes",  "Air des cimes"),
        reel(10, Symbol.PEAK),
        card(15, "second_souffle", "Second souffle"),
        card(20, "main_du_destin", "Main du destin"),
        reel(25, Symbol.LIGHTNING),
        card(30, "mirage_absolu",  "Mirage absolu"),
        card(35, "dernier_mot",    "Dernier mot"),
        reel(40, Symbol.THUNDER),
        card(45, "echo_eternel",   "Écho éternel"),
        reel(50, Symbol.SUMMIT));

    /** @param name le nom de la carte, comme dans assets/cards/definitions/sans_fin.json (vérifié par les tests) */
    private static Reward card(int floor, String cardId, String name) { return new Reward(floor, cardId, name, null); }

    private static Reward reel(int floor, Symbol reel) { return new Reward(floor, null, null, reel); }

    /** @return toutes les récompenses, de l'étage le plus bas au plus haut. */
    public static List<Reward> all() { return REWARDS; }

    /** @return les ids des cartes données par les paliers. */
    public static List<String> cardIds() {
        return REWARDS.stream().filter(reward -> !reward.isReel()).map(Reward::cardId).toList();
    }

    /** @return les rouleaux donnés par les paliers. */
    public static List<Symbol> reels() {
        return REWARDS.stream().filter(Reward::isReel).map(Reward::reel).toList();
    }

    /** @return {@code true} si {@code reel} se gagne à un palier du mode sans fin. */
    public static boolean isEndlessReel(Symbol reel) { return reels().contains(reel); }

    /** @return l'étage du palier qui donne {@code reel}, ou 0. */
    public static int floorOf(Symbol reel) {
        return REWARDS.stream().filter(reward -> reward.reel() == reel).mapToInt(Reward::floor).findFirst().orElse(0);
    }

    /** @return l'étage du palier qui donne la carte {@code cardId} (sa version « + » comprise), ou 0. */
    public static int floorOf(String cardId) {
        return REWARDS.stream().filter(reward -> reward.cardId() != null && cardId != null
                && (cardId.equals(reward.cardId()) || cardId.equals(reward.cardId() + "+")))
            .mapToInt(Reward::floor).findFirst().orElse(0);
    }

    /** @return les récompenses des étages au-dessus de {@code fromFloor}, jusqu'à {@code toFloor} compris. */
    public static List<Reward> between(int fromFloor, int toFloor) {
        List<Reward> earned = new ArrayList<>();
        for (Reward reward : REWARDS) if (reward.floor() > fromFloor && reward.floor() <= toFloor) earned.add(reward);
        return earned;
    }

    /** @return la prochaine récompense au-dessus de l'étage {@code best}, ou {@code null} s'il n'y en a plus. */
    public static Reward next(int best) {
        for (Reward reward : REWARDS) if (reward.floor() > best) return reward;
        return null;
    }

    /** @return le plus haut palier atteint avec le record {@code best} (0 : aucun). */
    public static int checkpoint(int best) { return Math.max(0, best) / EndlessRun.BOSS_EVERY * EndlessRun.BOSS_EVERY; }

    private EndlessRewards() { }
}
