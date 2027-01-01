package fr.astratime.lucky.progress;

import com.badlogic.gdx.Gdx;

import fr.astratime.lucky.entities.Symbol;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Statistiques de la partie, montrées dans les Options et comptées pour les
 * succès. Le mode ADMIN et le tutoriel n'y comptent pas (voir {@link PlayerProfile}).
 * Enregistrées dans le profil sous forme de texte : {@code "WINS:12,BINGOS:3,..."}.
 */
public final class PlayerStats {

    /** Les compteurs, dans l'ordre où les Options les montrent. */
    public enum Stat {
        /** Combats gagnés, tous modes confondus. */
        WINS,
        /** Plus gros coup infligé à un ennemi. */
        BEST_HIT,
        /** Bingos réussis. */
        BINGOS,
        /** Jeux bonus joués. */
        BONUS_GAMES,
        /** Gains gagnés en combat, au total (ce qui est dépensé ne se retire pas). */
        GAINS,
        /** Pièces gagnées à la fin des combats de l'Exploration. */
        COINS,
        /** Carrés réussis. */
        SQUARES,
        /** Tirages lancés. */
        SPINS,
        /** Combats gagnés avec moins de 10 % des PV (pour un succès, pas montré). */
        CLOSE_WINS(false),
        /** Combats gagnés avec tous les PV (pour un succès, pas montré). */
        FLAWLESS_WINS(false);

        private final boolean shown;

        Stat() { this(true); }

        Stat(boolean shown) { this.shown = shown; }

        /** @return {@code true} si la statistique est montrée dans les Options. */
        public boolean isShown() { return shown; }
    }

    private final Map<Stat, Long> values  = new EnumMap<>(Stat.class);
    /** Symboles dont le joueur a déjà fait le Bingo. */
    private final Set<Symbol>     bingoSymbols = EnumSet.noneOf(Symbol.class);

    /** Compteurs par rouleau, pour les défis (voir {@link Achievement#isChallenge()}). */
    public enum ReelStat {
        /** Combats gagnés (Exploration, Histoire) avec ce rouleau dans la machine. */
        WINS("RWIN"),
        /** Dégâts infligés en tout par ce symbole. */
        DAMAGE("RDMG"),
        /** Bingos de ce symbole. */
        BINGOS("RBGO");

        private final String key;

        ReelStat(String key) { this.key = key; }
    }

    private final Map<ReelStat, Map<Symbol, Long>> reelValues = new EnumMap<>(ReelStat.class);

    /** @return le compteur {@code stat} du rouleau {@code symbol} (0 au départ). */
    public long get(ReelStat stat, Symbol symbol) {
        Map<Symbol, Long> bySymbol = reelValues.get(stat);
        return bySymbol == null ? 0L : bySymbol.getOrDefault(symbol, 0L);
    }

    /** Ajoute {@code amount} au compteur {@code stat} du rouleau {@code symbol} (rien si négatif). */
    public void add(ReelStat stat, Symbol symbol, long amount) {
        if (amount <= 0 || symbol == null) return;
        reelValues.computeIfAbsent(stat, k -> new EnumMap<>(Symbol.class)).merge(symbol, amount, PlayerStats::saturatedAdd);
    }

    /** @return la valeur de {@code stat} (0 au départ). */
    public long get(Stat stat) { return values.getOrDefault(stat, 0L); }

    /** Ajoute {@code amount} à {@code stat} (rien si négatif). */
    public void add(Stat stat, long amount) {
        if (amount > 0) values.merge(stat, amount, PlayerStats::saturatedAdd);
    }

    /** Garde {@code value} si elle dépasse le record de {@code stat}. */
    public void record(Stat stat, long value) {
        if (value > get(stat)) values.put(stat, value);
    }

    /** Un Bingo de {@code symbol} : compté, et le symbole rejoint ceux déjà réussis. */
    public void addBingo(Symbol symbol) {
        add(Stat.BINGOS, 1);
        bingoSymbols.add(symbol);
        add(ReelStat.BINGOS, symbol, 1);
    }

    /** @return le nombre de symboles différents dont le Bingo a été réussi. */
    public int bingoSymbolCount() { return bingoSymbols.size(); }

    /** @return les statistiques en texte, pour le profil. */
    public String encode() {
        StringBuilder text = new StringBuilder();
        values.forEach((stat, value) -> text.append(text.isEmpty() ? "" : ",").append(stat.name()).append(':').append(value));
        StringBuilder symbols = new StringBuilder();
        for (Symbol symbol : bingoSymbols) symbols.append(symbols.isEmpty() ? "" : "+").append(symbol.name());
        if (!symbols.isEmpty()) text.append(text.isEmpty() ? "" : ",").append("SYMBOLS:").append(symbols);
        reelValues.forEach((stat, bySymbol) -> {
            StringBuilder part = new StringBuilder();
            bySymbol.forEach((symbol, value) -> part.append(part.isEmpty() ? "" : "+").append(symbol.name()).append('=').append(value));
            if (!part.isEmpty()) text.append(text.isEmpty() ? "" : ",").append(stat.key).append(':').append(part);
        });
        return text.toString();
    }

    /** @return les statistiques lues dans {@code text} (vides si {@code null}) ; ce qui est illisible est ignoré. */
    public static PlayerStats decode(String text) {
        PlayerStats stats = new PlayerStats();
        if (text == null) return stats;
        for (String part : text.split(",")) {
            int colon = part.indexOf(':');
            if (colon < 0) continue;
            String name  = part.substring(0, colon).trim();
            String value = part.substring(colon + 1).trim();
            if (name.equals("SYMBOLS")) {
                for (String symbol : value.split("\\+")) {
                    try {
                        stats.bingoSymbols.add(Symbol.valueOf(symbol));
                    } catch (IllegalArgumentException e) {
                        warn("symbole inconnu ignoré : " + symbol);
                    }
                }
                continue;
            }
            ReelStat reelStat = reelStatOf(name);
            if (reelStat != null) {
                for (String entry : value.split("\\+")) {
                    int equals = entry.indexOf('=');
                    try {
                        stats.add(reelStat, Symbol.valueOf(entry.substring(0, equals)), Long.parseLong(entry.substring(equals + 1)));
                    } catch (RuntimeException e) { // symbole inconnu, nombre illisible, '=' absent
                        warn("compteur de rouleau illisible ignoré : " + entry);
                    }
                }
                continue;
            }
            try {
                stats.values.put(Stat.valueOf(name), Math.max(0L, Long.parseLong(value)));
            } catch (IllegalArgumentException e) { // NumberFormatException aussi
                warn("statistique illisible ignorée : " + part);
            }
        }
        return stats;
    }

    private static ReelStat reelStatOf(String key) {
        for (ReelStat stat : ReelStat.values()) if (stat.key.equals(key)) return stat;
        return null;
    }

    /** Signale une donnée de sauvegarde illisible (sans planter : la sauvegarde reste utilisable). */
    private static void warn(String message) {
        if (Gdx.app != null) Gdx.app.error("PlayerStats", message);
    }

    private static long saturatedAdd(long a, long b) {
        long sum = a + b;
        return sum < 0 ? Long.MAX_VALUE : sum;
    }
}
