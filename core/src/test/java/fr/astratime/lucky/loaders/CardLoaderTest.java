package fr.astratime.lucky.loaders;

import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.Enemy;
import fr.astratime.lucky.entities.Player;
import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.context.CombatContext;
import fr.astratime.lucky.entities.context.PlayContext;
import fr.astratime.lucky.entities.context.SpinContext;
import fr.astratime.lucky.entities.context.TurnContext;
import fr.astratime.lucky.progress.PlayerProfile;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.function.Function;

/**
 * Charge les vrais fichiers JSON de assets/ (sans libGDX) : toute faute de frappe
 * dans une définition de carte, un type d'effet inconnu, une image manquante ou
 * un id inconnu dans le deck de départ fait échouer ces tests.
 */
class CardLoaderTest {

    /** Les tests du module core s'exécutent depuis core/ : les assets sont à côté. */
    private static final Path ASSETS = Path.of("..", "assets");

    private static final CardLoader.AssetReader READER = path -> {
        try {
            return Files.readString(ASSETS.resolve(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    };

    @Test
    void everyCardDefinitionLoads() {
        List<Card> cards = CardLoader.loadAll(READER);

        assertEquals(52 + 40 + 12 + 85 + 48 + 40 + 6 + 41 + 1, cards.size(),
            "4 suites de 13 cartes + 40 cartes spéciales (dont les 4 variantes du Joker, les 3 Étoiles, les 3 cartes à usure et le Ticket à gratter) + 12 cartes des donjons + 85 cartes des lieux + 48 cartes des archétypes (dont 12 du Valet à l'As et 7 de la Menue monnaie)"
                + " + 40 cartes des rois + 6 cartes des paliers du mode sans fin + 41 cartes de test (Bingo par symbole) + la carte de test du Jeu bonus");
        assertEquals(cards.size(), cards.stream().map(Card::getId).distinct().count(), "les ids doivent être uniques");
    }

    @Test
    void everyCardImageExists() {
        for (Card card : CardLoader.loadAll(READER)) {
            assertTrue(Files.exists(ASSETS.resolve(card.getAssetPath())),
                card.getId() + " : image introuvable " + card.getAssetPath());
        }
    }

    @Test
    void everySpecialCardHasItsClassicStyleArtInWhiteAndInColor() {
        for (Card card : CardLoader.loadAll(READER)) {
            String path = card.getAssetPath();
            if (!path.startsWith("cards/special/") && !path.startsWith("cards/test/")) continue;
            String name = path.substring(path.lastIndexOf('/') + 1);
            for (String dir : List.of("cards/special_classic/blanc/", "cards/special_classic/couleurs/")) {
                assertTrue(Files.exists(ASSETS.resolve(dir + name)), card.getId() + " : image introuvable " + dir + name);
            }
        }
        for (String face : List.of("cursed_joker.png", "russian_roulette.png")) {
            assertTrue(Files.exists(ASSETS.resolve("cards/special_classic/blanc/" + face)), face);
        }
    }

    @Test
    void everyCardShowsSomethingWhenPlayed() {
        for (Card card : CardLoader.loadAll(READER)) {
            assertFalse(card.getEffects().isEmpty(), card.getId() + " n'a aucun effet");
            PlayContext context = new PlayContext(new Player("Joueur", 100, List.of()));
            card.getEffects().forEach(effect -> effect.onPlay(context));
            assertFalse(context.getPopups().isEmpty(), card.getId() + " n'affiche aucun texte quand elle est jouée");
        }
    }

    @Test
    void starterDeckHasTwentyCardsTheAcesFacesAndFourSpecials() {
        List<Card> deck = CardLoader.loadStarterDeck(READER);
        Map<String, Long> copies = deck.stream().collect(Collectors.groupingBy(Card::getId, Collectors.counting()));

        assertEquals(PlayerProfile.DECK_SIZE, deck.size());
        for (String special : List.of("draw_2", "joker", "gain_500", "lucky_charm")) {
            assertEquals(1L, copies.get(special), special);
        }
        for (String suit : List.of("coeur", "trefle", "carreau", "pique")) {
            for (int rank : List.of(1, 11, 12, 13)) {
                assertEquals(1L, copies.get(rank + "_" + suit), rank + "_" + suit);
            }
        }
        assertNull(copies.get("magnet"), "l'Aimant n'est plus dans le deck de départ");
    }

    @Test
    void startingCollectionHoldsTheOldStarterCardsWithoutInTheSleeve() {
        Map<String, Integer> collection = CardLoader.loadStartingCollection(READER);

        assertFalse(collection.containsKey("in_the_sleeve"), "Dans la manche sera débloquée dans un autre donjon");
        assertEquals(2, collection.get("gain_500"), "Dans la manche est remplacée par un Gains +500");
        assertEquals(2, collection.get("draw_2"));
        assertEquals(27, collection.values().stream().mapToInt(Integer::intValue).sum());
        for (Map.Entry<String, Integer> entry : CardLoader.loadStarterDeckCopies(READER).entrySet()) {
            assertTrue(collection.getOrDefault(entry.getKey(), 0) >= entry.getValue(),
                "le deck de départ ne contient que des cartes possédées : " + entry.getKey());
        }
        assertDoesNotThrow(() -> CardLoader.loadDeck(collection, READER), "toutes les cartes de la collection existent");
    }

    @Test
    void eachCopyInTheStarterDeckIsADistinctCard() {
        List<Card> deck = CardLoader.loadStarterDeck(READER);
        Map<Card, Boolean> unique = new IdentityHashMap<>();
        deck.forEach(card -> unique.put(card, true));

        assertEquals(deck.size(), unique.size(), "deux exemplaires ne doivent pas partager la même instance");
    }

    @Test
    void unknownIdInTheStarterDeckIsRejected() {
        CardLoader.AssetReader withBadDeck = path -> path.endsWith("starter.json")
            ? "[ { \"id\": \"carte_inexistante\", \"copies\": 1 } ]"
            : READER.read(path);

        assertThrows(IllegalArgumentException.class, () -> CardLoader.loadStarterDeck(withBadDeck));
    }

    @Test
    void unknownEffectTypeIsRejected() {
        CardLoader.AssetReader withBadEffect = path -> path.endsWith("special.json")
            ? "[ { \"id\": \"x\", \"name\": \"X\", \"assetPath\": \"x.png\", \"effects\": [ { \"type\": \"INCONNU\" } ] } ]"
            : READER.read(path);

        assertThrows(IllegalArgumentException.class, () -> CardLoader.loadAll(withBadEffect));
    }

    @Test
    void potDeLutinIsAConsumableCardOutsideTheStarterDeck() {
        Card pot = CardLoader.cardFactory(READER).apply("pot_de_lutin");

        assertTrue(pot.isConsumable());
        assertTrue(CardLoader.loadStarterDeck(READER).stream().noneMatch(c -> c.getId().equals("pot_de_lutin")));
    }

    @Test
    void testBingoCardsForceTheJackpotOfTheirSymbol() {
        for (Symbol symbol : Symbol.values()) {
            if (symbol == Symbol.JOKER) continue;
            Card card = CardLoader.cardFactory(READER).apply("bingo_" + symbol.name().toLowerCase());
            TurnContext context = new TurnContext(new SpinContext(),
                new CombatContext(new Player("Joueur", 100, List.of()), new Enemy("Ennemi", 100)));
            card.getEffects().forEach(effect -> effect.apply(context));

            assertTrue(context.getSpinContext().isJackpotForced(), card.getId());
            assertEquals(symbol, context.getSpinContext().getJackpotSymbol(), card.getId());
        }
    }

    @Test
    void theBonusGameTestCardForcesABingoAndTheBonusGame() {
        Card card = CardLoader.cardFactory(READER).apply("jeu_bonus");
        TurnContext context = new TurnContext(new SpinContext(),
            new CombatContext(new Player("Joueur", 100, List.of()), new Enemy("Ennemi", 100)));
        card.getEffects().forEach(effect -> effect.apply(context));

        assertTrue(card.isConsumable());
        assertTrue(context.getSpinContext().isJackpotForced());
        assertTrue(context.getSpinContext().isBonusGameForced());
    }

    @Test
    void shopSellsConsumableCardsThatAreNotInTheStarterDeck() {
        Map<String, Integer> shop = CardLoader.loadShop(READER);
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("bingo", 20000);
        expected.put("russian_roulette", 15000);
        expected.put("corruption", 10000);
        expected.put("golden_reel", 2500);   // nouvelles cartes de l'échoppe (2026-11-06)
        expected.put("dealer_hand", 1500);
        expected.put("bounty", 1000);
        expected.put("lucky_strike", 1500);
        expected.put("scratch_ticket", 400); // Ticket à gratter (2026-11-20) : 4 C
        expected.put("jeu_bonus", 0); // carte de test du Jeu bonus (mode ADMIN seulement, voir GameScreen)
        for (Symbol symbol : Symbol.values()) {
            if (symbol != Symbol.JOKER) expected.put("bingo_" + symbol.name().toLowerCase(), 0); // cartes de test
        }
        assertEquals(List.copyOf(expected.entrySet()), List.copyOf(shop.entrySet()), "prix et ordre de l'échoppe");

        List<String> starter = CardLoader.loadStarterDeck(READER).stream().map(Card::getId).toList();
        for (String id : shop.keySet()) {
            assertTrue(CardLoader.cardFactory(READER).apply(id).isConsumable(), id + " doit être consommable");
            assertFalse(starter.contains(id), id + " ne s'obtient qu'à l'échoppe");
        }
    }

    @Test
    void everyReelSymbolHasItsBingoCard() {
        Set<String> ids = new HashSet<>();
        for (Card card : CardLoader.loadAll(READER)) ids.add(card.getId());
        List<fr.astratime.lucky.entities.Symbol> symbols =
            new ArrayList<>(fr.astratime.lucky.entities.SymbolRegistry.getAttackSymbols());
        symbols.addAll(fr.astratime.lucky.entities.SymbolRegistry.getDefenseSymbols());
        symbols.addAll(fr.astratime.lucky.entities.SymbolRegistry.getGainSymbols());
        for (fr.astratime.lucky.entities.Symbol symbol : symbols) {
            String id = fr.astratime.lucky.controllers.GameController.bingoGiftId(symbol);
            assertTrue(ids.contains(id), "carte Bingo offerte manquante : " + id);
        }
    }

    @Test
    void theBoutiqueSellsKnownCardsButNeitherChestNorCombatShopCards() {
        Map<String, Long> boutique = CardLoader.loadBoutique(READER);
        // Prix selon la note de force (Astra, 2026-11-05), recalés au simulateur le 2026-11-23 (10 lieux) ; notes 9 et
        // 10 réservées à l'Exploration difficile
        assertEquals(40_000_000L, boutique.get("gain_500"), "note 1");
        assertEquals(700_000_000L, boutique.get("11_coeur"), "note 5");
        assertEquals(5_000_000_000_000L, boutique.get("masque_du_joker"), "note 9");
        assertEquals(10_000_000_000_000L, boutique.get("1_pique"), "note 10");
        assertEquals(10_000_000_000_000L, boutique.get("in_the_sleeve"), "note 10");
        assertEquals(boutique.get("1_trefle"), boutique.get("etoile_filante"), "les Étoiles valent l'As de Trèfle");
        Set<String> shop = CardLoader.loadShop(READER).keySet();
        for (Map.Entry<String, Long> entry : boutique.entrySet()) {
            Card card = CardLoader.cardFactory(READER).apply(entry.getKey());
            assertTrue(entry.getValue() > 0, card.getId());
            assertFalse(shop.contains(card.getId()), card.getId() + " reste dans l'échoppe du combat");
        }
        for (String chest : List.of("pierre_a_aiguiser", "guillotine", "fortune_du_roi", "diamant_brut")) {
            assertFalse(boutique.containsKey(chest), chest + " ne s'obtient qu'au coffre");
        }
    }

    @Test
    void aPlusCardHasTheSameCardWithValuesUpByHalf() {
        Function<String, Card> factory = CardLoader.cardFactory(READER);
        Card king = factory.apply("13_trefle");
        Card plus = factory.apply("13_trefle+");

        assertTrue(king.isUpgradable());
        assertTrue(plus.isUpgraded());
        assertEquals("13_trefle+", plus.getId());
        assertEquals(king.getSuit(), plus.getSuit());
        assertEquals(king.getRank(), plus.getRank());
        assertTrue(plus.getName().endsWith(" +"));
        // Roi de Trèfle : Bonne étoile +10 et attaque +103, puis +15 et +155 ; ses gains (+30 %) ne changent pas.
        assertTrue(plus.getDescription().contains("Bonne étoile +15"), plus.getDescription());
        assertTrue(plus.getDescription().contains("+155"), plus.getDescription());
        assertTrue(plus.getDescription().contains("Gains +30 %"), plus.getDescription());
    }

    @Test
    void theSpadesPierceStopsAtAHundredPercent() {
        Card plus = CardLoader.cardFactory(READER).apply("13_pique+");
        assertTrue(plus.getDescription().contains("90%"), plus.getDescription());
    }

    @Test
    void theAcesHaveAPlusVersion() {
        Function<String, Card> factory = CardLoader.cardFactory(READER);
        for (String ace : List.of("1_coeur", "1_trefle", "1_carreau", "1_pique")) {
            assertTrue(factory.apply(ace).isUpgradable(), ace);
            assertNotEquals(factory.apply(ace).getDescription(), factory.apply(ace + "+").getDescription(), ace);
        }
    }

    @Test
    void aCardWithoutAValueToImproveHasNoPlusVersion() {
        Function<String, Card> factory = CardLoader.cardFactory(READER);
        assertFalse(factory.apply("bet").isUpgradable());
        assertThrows(IllegalArgumentException.class, () -> factory.apply("bet+"));
    }

    @Test
    void aDeckCanHoldPlusCards() {
        List<Card> deck = CardLoader.loadDeck(Map.of("13_coeur+", 2, "magnet", 1), READER);
        assertEquals(2, deck.stream().filter(Card::isUpgraded).count());
    }

    @Test
    void theRainbowPlusAddsAPotPlus() {
        Card rainbow = CardLoader.cardFactory(READER).apply("rainbow+");
        assertTrue(rainbow.getDescription().contains("Lutin +"), rainbow.getDescription());
    }

    @Test
    void everyArchetypeCardButTheWildOneHasARankAndStatBonuses() {
        Function<String, Card> factory = CardLoader.cardFactory(READER);
        for (String id : List.of("joker_sauvage", "gigue_du_lutin", "sceau_du_pharaon", "intimidation", "chamboule_tout")) {
            Card card = factory.apply(id);
            assertTrue(card.hasRank(), id);
            assertTrue(card.getEffects().stream().anyMatch(effect ->
                effect instanceof fr.astratime.lucky.entities.effects.ArchetypeStatsEffect), id);
        }
        assertEquals(13, factory.apply("joker_sauvage").getRank());
        assertEquals(1, factory.apply("couronne_du_fou").getRank(), "chaque archétype part de l'As");
        assertFalse(factory.apply("joker_cameleon").hasRank(), "le Joker caméléon reste une carte joker");
        assertFalse(factory.apply("magnet").hasRank(), "une carte spéciale sans archétype n'a pas de rang");
        fr.astratime.lucky.entities.effects.ArchetypeStatsEffect plus = factory.apply("joker_sauvage+").getEffects().stream()
            .filter(fr.astratime.lucky.entities.effects.ArchetypeStatsEffect.class::isInstance)
            .map(fr.astratime.lucky.entities.effects.ArchetypeStatsEffect.class::cast).findFirst().orElseThrow();
        assertEquals(150, plus.getAttackBonus(), "carte « + » : x1,5");
        assertEquals(4.5f, plus.getGainMultiplierAdd(), 1e-6);
    }
}
