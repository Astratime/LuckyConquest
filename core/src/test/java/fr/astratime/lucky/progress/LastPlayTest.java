package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.exploration.Dungeon;
import fr.astratime.lucky.entities.tower.Chapter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Bouton « Continuer » : le dernier combat lancé est retenu, relu, et seulement proposé s'il est encore ouvert. */
class LastPlayTest {

    @Test
    void everyModeSurvivesEncodeAndDecode() {
        for (LastPlay play : new LastPlay[]{
            LastPlay.exploration(Dungeon.TREFLE, true), LastPlay.exploration(Dungeon.PIQUE, false),
            LastPlay.story(Chapter.values()[0], false), LastPlay.story(Chapter.values()[1], true),
            LastPlay.endless(), LastPlay.croupier(), LastPlay.training(null)}) {
            assertEquals(play, LastPlay.decode(play.encode()), play.encode());
        }
    }

    @Test
    void unreadableTextGivesNothing() {
        assertNull(LastPlay.decode(null));
        assertNull(LastPlay.decode(""));
        assertNull(LastPlay.decode("NULLE_PART:X"));
        assertNull(LastPlay.decode("EXPLORATION:NULLE_PART:D"));
    }

    @Test
    void enteringADungeonIsRememberedAndOnlyOfferedWhileOpen() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = PlayerProfileTest.profile(storage);
        assertNull(profile.getLastPlay());

        profile.setLastDungeon(Dungeon.PIQUE, false); // premier lieu : ouvert dès le début
        assertEquals(LastPlay.exploration(Dungeon.PIQUE, false), PlayerProfileTest.profile(storage).getLastPlay());

        profile.setLastPlay(LastPlay.endless()); // pas encore ouvert : pas de « Continuer »
        assertNull(PlayerProfileTest.profile(storage).getLastPlay());
    }
}
