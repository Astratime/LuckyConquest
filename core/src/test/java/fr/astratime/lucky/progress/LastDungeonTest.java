package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.exploration.Dungeon;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Dernier donjon d'Exploration : l'Exploration ouverte depuis le menu revient dessus, dans le même mode. */
class LastDungeonTest {

    @Test
    void lastDungeonAndModeSurviveAReload() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = PlayerProfileTest.profile(storage);
        assertNull(profile.getLastDungeon());
        assertFalse(profile.isLastDungeonHard());

        profile.setLastDungeon(Dungeon.TREFLE, true);
        PlayerProfile reloaded = PlayerProfileTest.profile(storage);
        assertEquals(Dungeon.TREFLE, reloaded.getLastDungeon());
        assertTrue(reloaded.isLastDungeonHard());

        reloaded.setLastDungeon(Dungeon.PIQUE, false);
        assertEquals(Dungeon.PIQUE, PlayerProfileTest.profile(storage).getLastDungeon());
        assertFalse(PlayerProfileTest.profile(storage).isLastDungeonHard());
    }

    @Test
    void unknownDungeonIsIgnored() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        storage.put(PlayerProfile.KEY_LAST_DUNGEON, "NULLE_PART#D");
        assertNull(PlayerProfileTest.profile(storage).getLastDungeon());
    }
}
