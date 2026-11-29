package fr.astratime.lucky.sim;

import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.enemy.EnemyKind;
import fr.astratime.lucky.entities.tower.Chapter;
import fr.astratime.lucky.progress.Rank;
import fr.astratime.lucky.progress.StoryLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le journal de l'Histoire, écrit par le jeu, se relit dans le simulateur. */
class StoryLogTest {

    private static StoryLog.Entry entry(String mode, String chapter, int floor, EnemyKind enemy, boolean won) {
        Map<String, Integer> deck = new LinkedHashMap<>();
        deck.put("1_coeur+", 1);
        deck.put("heraut+", 1);
        return new StoryLog.Entry(mode, chapter, true, floor, 3, enemy.name(), true, Rank.LEGENDE.name(), 10, won, 32, 3,
            150_000, 120_000, 205_371, won ? 0 : 42.5, 9_000_000, deck, List.of(Symbol.FLAME.name(), Symbol.GONG.name()), true);
    }

    @Test
    void storyCroupierAndEndlessFightsAreReadBack(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("histoire.csv");
        Chapter last = Chapter.last();
        StoryLog.append(file, entry(StoryLog.STORY, last.name(), 0, last.getBoss(), false));
        StoryLog.append(file, entry(StoryLog.CROUPIER, null, 0, EnemyKind.GRAND_CROUPIER, true));
        StoryLog.append(file, entry(StoryLog.ENDLESS, null, 5, EnemyKind.GRAND_CROUPIER, true));

        List<String> lines = Files.readAllLines(file);
        assertEquals(StoryLog.HEADER, lines.get(0));
        assertEquals(4, lines.size());
        assertTrue(lines.get(1).endsWith(";true"), "un combat en mode ADMIN est marqué");

        List<BalanceSimulator.LoggedStoryFight> fights = BalanceSimulator.readStoryLog(file);
        assertEquals(3, fights.size());
        assertEquals(last.getBoss(), fights.get(0).enemy());
        assertFalse(fights.get(0).won());
        assertEquals(last.name(), fights.get(0).chapter());
        assertEquals(EnemyKind.GRAND_CROUPIER, fights.get(1).enemy());
        assertTrue(fights.get(1).won());
        assertEquals(Rank.LEGENDE, fights.get(1).rank());
        assertEquals(10, fights.get(1).prestige());
        assertEquals(150_000, fights.get(1).hpStart());
        assertEquals(Map.of("1_coeur+", 1, "heraut+", 1), fights.get(1).deck());
        assertEquals(List.of(Symbol.FLAME, Symbol.GONG), fights.get(1).machine());
        assertTrue(fights.get(2).difficulty().isEndless());
        assertEquals(5, fights.get(2).floor());
    }
}
