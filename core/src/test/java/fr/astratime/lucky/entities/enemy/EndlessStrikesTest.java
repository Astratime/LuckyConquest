package fr.astratime.lucky.entities.enemy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mode sans fin (Astra, 2026-12-05) : coups x2, symboles qui frappent plus fréquents, une Épée pour ceux qui n'en ont pas. */
class EndlessStrikesTest {

    private static final Difficulty FLOOR_1 = Difficulty.endless(1);

    @Test
    void endlessHitsTwiceAsHard() {
        for (EnemyKind kind : EnemyKind.values()) {
            if (!kind.isTower()) continue; // le mode sans fin reprend les ennemis de la Tour
            int hit = kind.hurt(1_000, FLOOR_1);
            int base = Math.round(kind.empowered(1_000, FLOOR_1)
                * EnemyKind.TOWER_LATE_DAMAGE * kind.drainScale(FLOOR_1) / 10_000f);
            if (base > 0 && base < Integer.MAX_VALUE / 4) {
                assertEquals(base * EnemyKind.ENDLESS_DAMAGE_FACTOR, hit, base * 0.01 + 2, kind.name());
            }
        }
    }

    @Test
    void strikesComeTwiceAsOften() {
        Map<EnemySymbol, Integer> weights = EnemyKind.endlessWeights(
            Map.of(EnemySymbol.SWORD, 2, EnemySymbol.SHIELD, 2, EnemySymbol.POTION, 1));
        assertEquals(4, weights.get(EnemySymbol.SWORD));
        assertEquals(2, weights.get(EnemySymbol.SHIELD));
        assertEquals(1, weights.get(EnemySymbol.POTION));
    }

    @Test
    void everyEndlessEnemyCanStrike() {
        for (EnemyKind kind : EnemyKind.values()) {
            for (int phase = 1; phase <= 3; phase++) {
                Map<EnemySymbol, Integer> weights = kind.getSpinWeights(phase, FLOOR_1);
                if (weights.isEmpty()) continue;
                assertTrue(weights.keySet().stream().anyMatch(EnemySymbol::isStrike), kind + " phase " + phase);
            }
        }
    }

    @Test
    void mirrorGetsASword() {
        Map<EnemySymbol, Integer> normal = EnemyKind.MIROIR.getSpinWeights(1);
        Map<EnemySymbol, Integer> endless = EnemyKind.MIROIR.getSpinWeights(1, FLOOR_1);
        int total = normal.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(total / 2, endless.get(EnemySymbol.SWORD));
        assertEquals(normal, EnemyKind.MIROIR.getSpinWeights(1, Difficulty.NORMAL));
    }
}
