package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.enemy.EnemyKind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Les succès Steam suivent ceux du jeu : le profil prévient de chaque succès atteint, une seule fois. */
class AchievementListenerTest {

    @Test
    void eachNewAchievementIsReportedOnce() {
        PlayerProfile profile = PlayerProfileTest.profile(new PlayerProfileTest.MemoryStorage());
        List<Achievement> reported = new ArrayList<>();
        profile.setAchievementListener(reported::add);
        EnemyKind golden = Bestiary.goldenEnemies().iterator().next();

        profile.defeatGolden(golden);
        profile.checkAchievements();
        profile.checkAchievements();

        assertEquals(1, reported.stream().filter(a -> a == Achievement.GOLDEN_FIRST).count());
        assertTrue(profile.isUnlocked(Achievement.GOLDEN_FIRST));
    }

    @Test
    void noListenerMeansNothingHappens() {
        PlayerProfile profile = PlayerProfileTest.profile(new PlayerProfileTest.MemoryStorage());
        profile.setAchievementListener(null);
        profile.defeatGolden(Bestiary.goldenEnemies().iterator().next());
        assertTrue(profile.checkAchievements().contains(Achievement.GOLDEN_FIRST));
    }

    @Test
    void apiNamesFitSteamRules() {
        // Steamworks : noms d'API en lettres, chiffres et _, uniques (l'énumération les garantit uniques).
        for (Achievement achievement : Achievement.values()) {
            assertTrue(achievement.name().matches("[A-Z0-9_]{1,64}"), achievement.name());
        }
    }
}
