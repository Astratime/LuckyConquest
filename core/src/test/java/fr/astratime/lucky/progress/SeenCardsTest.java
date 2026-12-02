package fr.astratime.lucky.progress;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Repère « NOUVEAU » de la Table du croupier : une carte obtenue reste nouvelle jusqu'à la visite suivante. */
class SeenCardsTest {

    @Test
    void startingCardsAreNotNewAndAWonCardIsUntilSeen() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = PlayerProfileTest.profile(storage);
        for (String id : profile.getCollection().keySet()) assertFalse(profile.isNewCard(id), id);

        String won = "1_pique";
        assertFalse(profile.getCollection().containsKey(won), "la carte de test ne doit pas être de départ");
        assertTrue(profile.buyCard(won, 0));
        assertTrue(profile.isNewCard(won));
        assertTrue(PlayerProfileTest.profile(storage).isNewCard(won), "toujours nouvelle après un rechargement");

        profile.markCardsSeen();
        assertFalse(profile.isNewCard(won));
        assertFalse(PlayerProfileTest.profile(storage).isNewCard(won));
    }

    @Test
    void anOldSaveWithoutTheKeyHasNothingNew() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = PlayerProfileTest.profile(storage);
        assertTrue(profile.buyCard("1_pique", 0));
        storage.put(PlayerProfile.KEY_SEEN_CARDS, null);
        assertFalse(PlayerProfileTest.profile(storage).isNewCard("1_pique"));
    }
}
