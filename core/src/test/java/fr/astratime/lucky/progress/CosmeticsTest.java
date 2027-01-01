package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.enemy.EnemyKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Cosmétiques : possédés d'origine, débloqués par le bestiaire ou achetés, choisis et enregistrés. */
class CosmeticsTest {

    private static PlayerProfile profile(PlayerProfileTest.MemoryStorage storage) {
        return PlayerProfileTest.profile(storage);
    }

    @Test
    void aNewPlayerWearsTheOriginalCosmeticsAndOwnsOnlyThem() {
        PlayerProfile profile = profile(new PlayerProfileTest.MemoryStorage());

        for (Cosmetic.Kind kind : Cosmetic.Kind.values()) {
            assertEquals(Cosmetic.defaultOf(kind), profile.getCosmetic(kind));
        }
        for (Cosmetic cosmetic : Cosmetic.values()) {
            assertEquals(cosmetic.isDefault(), profile.ownsCosmetic(cosmetic), cosmetic.name());
        }
        assertFalse(profile.chooseCosmetic(Cosmetic.BACK_NEON));
        assertEquals(Cosmetic.BACK_CLASSIC, profile.getCosmetic(Cosmetic.Kind.BACK));
    }

    @Test
    void eachKindHasOneOriginalAndEveryStyleHasItsImages() {
        for (Cosmetic.Kind kind : Cosmetic.Kind.values()) {
            assertEquals(1, List.of(Cosmetic.values()).stream()
                .filter(cosmetic -> cosmetic.getKind() == kind && cosmetic.isDefault()).count());
        }
        assertNull(Cosmetic.BACK_CLASSIC.getBackPath());
        assertEquals("cosmetics/neon/back.png", Cosmetic.BACK_NEON.getBackPath());
        assertEquals("cosmetics/or/felt.png", Cosmetic.FELT_GOLD.getFeltPath());
        assertEquals("cosmetics/abysses/", Cosmetic.MACHINE_ABYSS.getMachineFolder());
        assertNull(Cosmetic.BACK_NEON.getFeltPath());
    }

    @Test
    void buyingACosmeticCostsItsPriceWearsItAndIsSaved() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = profile(storage);
        long price = Cosmetic.FELT_WOOD.getGoal();

        assertFalse(profile.buyCosmetic(Cosmetic.FELT_WOOD), "pas assez de pièces");
        profile.addCoins(price + 5);
        assertFalse(profile.buyCosmetic(Cosmetic.FELT_NEON), "un cosmétique de succès ne s'achète pas");
        assertTrue(profile.buyCosmetic(Cosmetic.FELT_WOOD));
        assertEquals(5L, profile.getCoins());
        assertEquals(Cosmetic.FELT_WOOD, profile.getCosmetic(Cosmetic.Kind.FELT));
        assertFalse(profile.buyCosmetic(Cosmetic.FELT_WOOD), "déjà acheté");

        PlayerProfile relaunched = profile(storage);
        assertTrue(relaunched.ownsCosmetic(Cosmetic.FELT_WOOD));
        assertEquals(Cosmetic.FELT_WOOD, relaunched.getCosmetic(Cosmetic.Kind.FELT));
        assertTrue(relaunched.chooseCosmetic(Cosmetic.FELT_CLASSIC));
        assertEquals(Cosmetic.FELT_CLASSIC, profile(storage).getCosmetic(Cosmetic.Kind.FELT));
    }

    @Test
    void bestiaryCosmeticsUnlockWithDefeatedEnemies() {
        PlayerProfile profile = profile(new PlayerProfileTest.MemoryStorage());
        List<EnemyKind> enemies = fr.astratime.lucky.progress.Bestiary.enemies();
        int goal = (int) Cosmetic.BACK_ABYSS.getGoal();

        for (int i = 0; i < goal - 1; i++) profile.defeat(enemies.get(i));
        assertFalse(profile.ownsCosmetic(Cosmetic.BACK_ABYSS));
        assertArrayEquals(new int[]{goal - 1, goal}, profile.getCosmeticProgress(Cosmetic.BACK_ABYSS));
        profile.defeat(enemies.get(goal - 1));
        assertTrue(profile.ownsCosmetic(Cosmetic.BACK_ABYSS));
        assertTrue(profile.chooseCosmetic(Cosmetic.BACK_ABYSS));

        assertEquals(enemies.size(), profile.getCosmeticProgress(Cosmetic.MACHINE_ABYSS)[1]);
        enemies.forEach(profile::defeat);
        assertTrue(profile.ownsCosmetic(Cosmetic.MACHINE_ABYSS));
    }

    @Test
    void adminWearsEverythingWithoutBuyingOrSavingTheChoice() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = profile(storage);
        profile.addCoins(Cosmetic.BACK_GOLD.getGoal());
        profile.setAdmin(true);

        assertTrue(profile.ownsCosmetic(Cosmetic.MACHINE_GOLD));
        assertFalse(profile.buyCosmetic(Cosmetic.BACK_GOLD));
        assertTrue(profile.chooseCosmetic(Cosmetic.MACHINE_GOLD));
        assertEquals(Cosmetic.MACHINE_GOLD, profile.getCosmetic(Cosmetic.Kind.MACHINE));

        profile.setAdmin(false);
        assertEquals(Cosmetic.MACHINE_CLASSIC, profile.getCosmetic(Cosmetic.Kind.MACHINE));
        assertEquals(Cosmetic.MACHINE_CLASSIC, profile(storage).getCosmetic(Cosmetic.Kind.MACHINE));
        assertEquals(Cosmetic.BACK_GOLD.getGoal(), profile.getCoins());
    }

    @Test
    void theTreasureStyleUnlocksWithGoldenEnemiesAndGivesTwoAchievements() {
        PlayerProfile profile = profile(new PlayerProfileTest.MemoryStorage());
        List<EnemyKind> golden = List.copyOf(Bestiary.goldenEnemies());

        for (int i = 0; i < Cosmetic.BACK_TREASURE.getGoal() - 1; i++) profile.defeatGolden(golden.get(i));
        assertFalse(profile.ownsCosmetic(Cosmetic.BACK_TREASURE));
        assertArrayEquals(new int[]{7, 8}, profile.getCosmeticProgress(Cosmetic.BACK_TREASURE));
        assertTrue(profile.checkAchievements().contains(Achievement.GOLDEN_FIRST));

        profile.defeatGolden(golden.get(7));
        assertTrue(profile.ownsCosmetic(Cosmetic.BACK_TREASURE));
        assertFalse(profile.ownsCosmetic(Cosmetic.FELT_TREASURE));
        assertFalse(profile.ownsCosmetic(Cosmetic.MACHINE_TREASURE));
        assertFalse(profile.buyCosmetic(Cosmetic.BACK_TREASURE), "le style Trésor ne s'achète pas");

        golden.forEach(profile::defeatGolden);
        assertTrue(profile.ownsCosmetic(Cosmetic.MACHINE_TREASURE));
        assertTrue(profile.checkAchievements().contains(Achievement.GOLDEN_ALL));
        assertEquals("cosmetics/tresor/back.png", Cosmetic.BACK_TREASURE.getBackPath());
    }

    @Test
    void challengesCountPerReelAndUnlockTheTrophyStyle() {
        PlayerProfileTest.MemoryStorage storage = new PlayerProfileTest.MemoryStorage();
        PlayerProfile profile = profile(storage);
        assertEquals(9, Achievement.challengeCount());
        assertArrayEquals(new int[]{0, 3}, profile.getCosmeticProgress(Cosmetic.BACK_TROPHY));

        profile.recordStats(stats -> {
            stats.add(PlayerStats.ReelStat.DAMAGE, Symbol.CHERRY, 999_999L);
            for (int i = 0; i < 10; i++) stats.addBingo(Symbol.SEVEN);
            stats.add(PlayerStats.ReelStat.WINS, Symbol.PIGGY_BANK, 24);
        });
        List<Achievement> first = profile.checkAchievements();
        assertTrue(first.contains(Achievement.CHALLENGE_SEVEN));
        assertFalse(first.contains(Achievement.CHALLENGE_CHERRY), "999 999 dégâts : pas encore le million");
        assertEquals(999_999L, profile.getChallengeProgress(Achievement.CHALLENGE_CHERRY));

        profile.recordStats(stats -> {
            stats.add(PlayerStats.ReelStat.DAMAGE, Symbol.CHERRY, 1L);
            stats.add(PlayerStats.ReelStat.WINS, Symbol.PIGGY_BANK, 1);
        });
        assertTrue(profile.checkAchievements().containsAll(List.of(Achievement.CHALLENGE_CHERRY, Achievement.CHALLENGE_PIGGY)));
        assertTrue(profile.ownsCosmetic(Cosmetic.BACK_TROPHY), "3 défis réussis : le dos Trophée");
        assertFalse(profile.ownsCosmetic(Cosmetic.FELT_TROPHY));
        assertFalse(profile.buyCosmetic(Cosmetic.BACK_TROPHY), "le style Trophée ne s'achète pas");
        assertEquals("cosmetics/trophee/back.png", Cosmetic.BACK_TROPHY.getBackPath());

        PlayerStats reloaded = profile(storage).getStats();
        assertEquals(1_000_000L, reloaded.get(PlayerStats.ReelStat.DAMAGE, Symbol.CHERRY), "les compteurs par rouleau sont sauvegardés");
        assertEquals(10L, reloaded.get(PlayerStats.ReelStat.BINGOS, Symbol.SEVEN));
        assertEquals(25L, reloaded.get(PlayerStats.ReelStat.WINS, Symbol.PIGGY_BANK));
    }
}
