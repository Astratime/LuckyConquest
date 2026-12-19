package fr.astratime.lucky.progress;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.astratime.lucky.Edition;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EditionTest {

    private static PlayerProfile profile() {
        Map<String, Integer> cards = new LinkedHashMap<>();
        for (int i = 0; i < 20; i++) cards.put("carte_" + i, 1);
        return new PlayerProfile(new PlayerProfileTest.MemoryStorage(), cards, cards);
    }

    @AfterEach
    void backToDevelopment() { Edition.reset(); }

    @Test
    void adminWorksInDevelopment() {
        PlayerProfile profile = profile();
        assertTrue(Edition.isAdminAvailable());
        profile.setAdmin(true);
        assertTrue(profile.isAdmin());
    }

    @Test
    void steamEditionNeverTurnsAdminOn() {
        Edition.markSteam();
        PlayerProfile profile = profile();
        assertFalse(Edition.isAdminAvailable());
        profile.setAdmin(true);
        assertFalse(profile.isAdmin());
    }
}
