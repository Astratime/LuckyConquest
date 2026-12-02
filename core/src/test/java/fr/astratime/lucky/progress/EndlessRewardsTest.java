package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.tower.EndlessRewards;
import fr.astratime.lucky.entities.tower.EndlessRun;
import fr.astratime.lucky.loaders.CardLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Paliers du mode sans fin (2026-12-02) : départ au plus haut palier, récompenses données une seule fois. */
class EndlessRewardsTest {

    private static final CardLoader.AssetReader READER = path -> {
        try {
            return Files.readString(Path.of("..", "assets").resolve(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    };

    @Test
    void everyCheckpointRewardIsAKnownCardOrAReelOnABossFloor() {
        Map<String, Card> cards = CardLoader.loadAll(READER).stream().collect(Collectors.toMap(Card::getId, Function.identity()));
        assertEquals(10, EndlessRewards.all().size());
        int previous = 0;
        for (EndlessRewards.Reward reward : EndlessRewards.all()) {
            assertTrue(EndlessRun.isBossFloor(reward.floor()), "un palier : un étage de boss (" + reward.floor() + ")");
            assertTrue(reward.floor() > previous, "dans l'ordre des étages");
            previous = reward.floor();
            if (reward.isReel()) {
                assertTrue(PlayerProfile.allReels().contains(reward.reel()), reward.reel() + " se met dans une machine");
                assertFalse(ReelShop.getPrices().containsKey(reward.reel()), "pas en vente : " + reward.reel());
            } else {
                Card card = cards.get(reward.cardId());
                assertNotNull(card, reward.cardId());
                assertEquals(card.getName(), reward.cardName(), "même nom que dans sans_fin.json");
                assertFalse(CardLoader.loadBoutique(READER).containsKey(reward.cardId()), "pas en vente : " + reward.cardId());
            }
        }
        assertEquals(List.of(Symbol.PEAK, Symbol.LIGHTNING, Symbol.THUNDER, Symbol.SUMMIT), EndlessRewards.reels());
    }

    @Test
    void checkpointsFollowTheRecord() {
        assertEquals(0, EndlessRewards.checkpoint(0));
        assertEquals(0, EndlessRewards.checkpoint(4));
        assertEquals(5, EndlessRewards.checkpoint(5));
        assertEquals(10, EndlessRewards.checkpoint(14));
        assertEquals(1, EndlessRun.startAfter(0));
        assertEquals(11, EndlessRun.startAfter(10));
    }

    @Test
    void eachCheckpointRewardIsGivenOnceAndSaved() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = PlayerProfileTest.profile(storage);
        assertTrue(profile.winEndlessFloor(4).rewards().isEmpty());
        assertEquals(0, profile.getEndlessCheckpoint());

        PlayerProfile.EndlessWin five = profile.winEndlessFloor(5);
        assertTrue(five.record());
        assertEquals(List.of("air_des_cimes"), five.rewards().stream().map(EndlessRewards.Reward::cardId).toList());
        assertEquals(1, profile.getOwnedCopies("air_des_cimes"));
        assertEquals(5, profile.getEndlessCheckpoint());

        PlayerProfile.EndlessWin twelve = profile.winEndlessFloor(12);
        assertEquals(List.of(Symbol.PEAK), twelve.rewards().stream().map(EndlessRewards.Reward::reel).toList());
        assertTrue(profile.ownsReel(Symbol.PEAK));
        assertTrue(profile.winEndlessFloor(10).rewards().isEmpty(), "pas deux fois");

        PlayerProfile reloaded = PlayerProfileTest.profile(storage);
        assertEquals(10, reloaded.getEndlessCheckpoint());
        assertEquals(1, reloaded.getOwnedCopies("air_des_cimes"));
        assertTrue(reloaded.ownsReel(Symbol.PEAK));
        assertFalse(reloaded.ownsReel(Symbol.LIGHTNING));
    }

    @Test
    void anOldRecordGetsItsRewardsAtLoad() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        storage.put(PlayerProfile.KEY_ENDLESS_BEST, "26");
        PlayerProfile profile = PlayerProfileTest.profile(storage);
        assertTrue(profile.ownsReel(Symbol.LIGHTNING));
        assertEquals(1, profile.getOwnedCopies("main_du_destin"));
        assertFalse(profile.ownsReel(Symbol.THUNDER));
    }

    @Test
    void adminWinsNoReward() {
        PlayerProfile profile = PlayerProfileTest.profile(new PlayerProfileTest.MemoryStorage());
        profile.setAdmin(true);
        assertTrue(profile.winEndlessFloor(50).rewards().isEmpty());
        profile.setAdmin(false);
        assertEquals(0, profile.getOwnedCopies("air_des_cimes"));
        assertFalse(profile.ownsReel(Symbol.SUMMIT));
    }
}
