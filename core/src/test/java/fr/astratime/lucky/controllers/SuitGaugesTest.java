package fr.astratime.lucky.controllers;

import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.Enemy;
import fr.astratime.lucky.entities.LastingEffects;
import fr.astratime.lucky.entities.Player;
import fr.astratime.lucky.entities.RankBonus;
import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.SymbolRegistry;
import fr.astratime.lucky.entities.context.CombatContext;
import fr.astratime.lucky.entities.context.PlayContext;
import fr.astratime.lucky.entities.context.TurnContext;
import fr.astratime.lucky.entities.effects.AceOfDiamondsEffect;
import fr.astratime.lucky.entities.effects.AceOfHeartsEffect;
import fr.astratime.lucky.entities.effects.AceOfSpadesEffect;
import fr.astratime.lucky.entities.effects.CorruptionEffect;
import fr.astratime.lucky.entities.effects.Effect;
import fr.astratime.lucky.entities.effects.GainsMultiplierEffect;
import fr.astratime.lucky.entities.effects.SpadeIgnoreDefenseEffect;
import fr.astratime.lucky.entities.events.CorruptionEvent;
import fr.astratime.lucky.entities.events.GaugeFilledEvent;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Jauges des couleurs (Lames, Sang, Coffre), leurs As, la Corruption et l'échoppe. */
class SuitGaugesTest {

    private final Player player = new Player("Joueur", 100, List.of());
    private final Enemy  enemy  = new Enemy("Ennemi", 1_000_000);
    private final LastingEffects lasting = player.getLastingEffects();

    /** Joue les effets (pose) puis prépare le tour, comme GameController et TurnEngine. */
    private TurnContext prepare(Effect... effects) {
        List<Effect> pending = new ArrayList<>();
        for (Effect effect : effects) {
            PlayContext play = new PlayContext(player);
            effect.onPlay(play);
            pending.addAll(play.getEffectsForSpin());
            if (play.getGains() != 0) player.addGains(play.getGains());
        }
        return new PreparationResolver().resolve(pending, player, enemy);
    }

    private static SymbolAction action(Symbol symbol, int slot) {
        return new SymbolAction(symbol, slot, SymbolRegistry.getAction(symbol).orElseThrow());
    }

    @Test
    void spadesAddBladesThatBoostEveryAttackForTheCombat() {
        CombatContext combat = prepare(new SpadeIgnoreDefenseEffect(113, 3, 10)).getCombatContext();
        assertEquals(3, lasting.getBlades());
        assertEquals(10, combat.getPiercePercent());
        assertFalse(combat.isIgnoreDefense(), "une petite Pique ne perce qu'une part de la défense");

        TurnContext nextTurn = prepare();
        assertEquals(3 * PreparationResolver.BLADE_ATTACK, nextTurn.getCombatContext().getAttackBonus(),
            "les Lames restent d'un tour à l'autre");
    }

    @Test
    void aceOfSpadesCashesInTheBlades() {
        lasting.addBlades(4);
        player.addGains(1000); // 10 % = 100 : pas assez pour une Lame de plus

        CombatContext combat = prepare(new AceOfSpadesEffect()).getCombatContext();

        assertEquals(0, lasting.getBlades());
        assertEquals(3f, combat.getAttackFactor(), 1e-6, "1 + 0,5 x 4 Lames");
        assertEquals(4 * PreparationResolver.BLADE_ATTACK, combat.getAttackBonus(), "les Lames tranchent une dernière fois");
        assertEquals(80, combat.getPiercePercent(), "l'As de Pique perce 80 % de la défense");
        assertFalse(combat.isIgnoreDefense());
        assertEquals(1000, player.getGains(), "pas de Lame achetée : aucun gain consommé pour rien");
        assertEquals(100, new AceOfSpadesEffect(1.5f).piercePercent(), "sa version « + » perce tout");
    }

    @Test
    void overhealFillsTheBloodThatTheAceOfHeartsTurnsIntoAttack() {
        CombatContext combat = new CombatContext(player, new Enemy("Ennemi", 1_000)); // 60 dégâts = 6 % de ses PV
        combat.addLifeDrainPercent(50);
        List<?> events = SymbolRegistry.getAction(Symbol.TRIPLE_SEVEN).orElseThrow().resolve(combat); // 60 dégâts

        assertEquals(30, lasting.getBlood(), "joueur à pleine vie : tout le soin (50 % x 6 % x 100 PV x 10 = 30) part dans le Sang");
        assertTrue(events.stream().anyMatch(e -> e instanceof GaugeFilledEvent));

        player.takeDamage(50);
        CombatContext frenzy = prepare(new AceOfHeartsEffect()).getCombatContext();
        // Puissance (2026-11-18) : Frénésie +1 (2 x 50 % de vie manquante), Sang +0,3 (30 Sang pour 100 PV max)
        assertEquals(2.3f, frenzy.getAttackFactor(), 1e-6);
        assertEquals(0, frenzy.getAttackBonus());
        assertEquals(0, lasting.getBlood());
    }

    @Test
    void theAceOfHeartsBonusIsLimitedByTheBloodGaugeMaximum() {
        lasting.addBlood(1_000_000);
        assertEquals(500, lasting.getBlood(), "jauge de Sang plafonnée à 5 fois les PV max (100 PV : 500)");
        CombatContext frenzy = prepare(new AceOfHeartsEffect()).getCombatContext();
        assertEquals(1f + CombatContext.GAUGE_POWER_CAP, frenzy.getAttackFactor(), 1e-6,
            "Sang : Puissance +1 par PV max de Sang, plafonnée");
    }

    @Test
    void leftoverShieldFillsTheVaultThatTheAceOfDiamondsUnleashes() {
        CombatContext combat = new CombatContext(player, enemy);
        Symbol[] symbols = { Symbol.DIAMOND, null, null };
        new CombatResolver().resolve(combat, List.of(action(Symbol.DIAMOND, 0)), symbols, List.of());
        player.takeDamage(10); // une Épée de l'ennemi, absorbée par le bouclier
        TurnEngine.storeLeftoverShield(player);
        assertEquals(20 - 10, lasting.getVault(), "bouclier 20, attaque 10 : il reste 10 pour le Coffre");
        assertEquals(0, player.getShield(), "le bouclier ne dure qu'un tour");

        lasting.addVault(990);
        TurnContext turn = prepare(new AceOfDiamondsEffect());
        assertEquals(1f + 1000 / 10 / 50f, turn.getCombatContext().getAttackFactor(), 1e-6,
            "As de Carreau : 1 000 de Coffre = 100 d'attaque, soit Puissance +2 (coup de référence 50)");
        assertEquals(0, lasting.getVault(), "le Coffre est vidé");
    }

    @Test
    void aceOfDiamondsVaultExplodesWhenNoAttackSymbolIsDrawn() {
        lasting.addVault(100_000);
        CombatContext combat = prepare(new AceOfDiamondsEffect()).getCombatContext();
        long hpBefore = enemy.getHp();
        Symbol[] symbols = { Symbol.DIAMOND, Symbol.DIAMOND, null };
        new CombatResolver().resolve(combat, List.of(action(Symbol.DIAMOND, 0), action(Symbol.DIAMOND, 1)), symbols, List.of());
        assertEquals(100_000, hpBefore - enemy.getHp(), "sans symbole d'attaque, le Coffre explose, défense ignorée");
    }

    @Test
    void aceOfDiamondsVaultDoesNotExplodeWhenAnAttackSymbolIsDrawn() {
        lasting.addVault(100_000);
        CombatContext combat = prepare(new AceOfDiamondsEffect()).getCombatContext();
        long hpBefore = enemy.getHp();
        Symbol[] symbols = { Symbol.CHERRY, Symbol.DIAMOND, null };
        new CombatResolver().resolve(combat, List.of(action(Symbol.CHERRY, 0), action(Symbol.DIAMOND, 1)), symbols, List.of());
        assertTrue(hpBefore - enemy.getHp() < 100_000, "avec une attaque, le Coffre ne sert que de bonus d'attaque");
        assertTrue(hpBefore - enemy.getHp() > 0);
    }

    @Test
    void diamondsMultiplyTheLeftoverShieldThatFillsTheVault() {
        player.addShield(100);
        TurnEngine.storeLeftoverShield(player, 3.5f); // ex : 2 de Carreau (+0,5) et Roi de Carreau (+1,5), base x1
        assertEquals(350, lasting.getVault());

        lasting.addVault(LastingEffects.MAX_VAULT);
        assertEquals(150_000, lasting.getVault(), "Coffre plafonné à 150 000 (Astra)");
        assertEquals(1f + CombatContext.GAUGE_POWER_CAP, prepare(new AceOfDiamondsEffect()).getCombatContext().getAttackFactor(),
            1e-6, "Coffre plein : Puissance plafonnée");
    }

    @Test
    void fullVaultGivesMaxPowerAtLegendPrestigeTen() {
        // Astra 2026-11-28 : Coffre plein, l'As de Carreau ne donnait que +0,07 au Prestige X (150 000 fixes)
        RankBonus bonus = fr.astratime.lucky.progress.Rank.LEGENDE.getBonus().withPrestige(10);
        Player legend = new Player("Légende", 100, List.of(), bonus, Symbol.classicReels());
        LastingEffects gauges = legend.getLastingEffects();
        assertEquals(Player.referenceHit(bonus) * LastingEffects.VAULT_CAP_REFERENCE_HITS, gauges.getMaxVault());
        gauges.addVault(Integer.MAX_VALUE);
        assertEquals(gauges.getMaxVault(), gauges.getVault());
        TurnContext turn = new PreparationResolver().resolve(List.of(new AceOfDiamondsEffect()), legend, enemy);
        assertEquals(1f + CombatContext.GAUGE_POWER_CAP, turn.getCombatContext().getAttackFactor(), 1e-3,
            "Coffre plein : Puissance +5 quel que soit le rang ou le Prestige");
    }

    @Test
    void lowRankVaultKeepsTheOldMaximum() {
        assertEquals(LastingEffects.MAX_VAULT, lasting.getMaxVault(), "sans rang : 150 000, comme avant");
    }

    @Test
    void corruptionLastsThreeTurnsAndCostsTenPercentEachTurn() {
        player.addGains(1000);
        prepare(new CorruptionEffect(3)); // tour 1 : celui où la carte est jouée
        lasting.endTurn();

        for (int turn = 2; turn <= 3; turn++) {
            TurnContext context = new PreparationResolver().resolve(List.of(), player, enemy);
            assertEquals(CorruptionEffect.FACTOR, context.getCombatContext().getAttackFactor(), 1e-6);
            assertEquals(CorruptionEffect.FACTOR, context.getCombatContext().getDefenseFactor(), 1e-6);
            assertTrue(context.getEvents().stream().anyMatch(e -> e instanceof CorruptionEvent));
            lasting.endTurn();
        }
        assertEquals(729, player.getGains(), "1000 x 0,9 x 0,9 x 0,9");
        assertEquals(1f, new PreparationResolver().resolve(List.of(), player, enemy)
            .getCombatContext().getAttackFactor(), 1e-6, "la Corruption est terminée");
    }

    @Test
    void potDeLutinDoublesTheGauges() {
        lasting.addBlades(2);
        lasting.addBlood(10);
        lasting.addVault(30);

        prepare(new GainsMultiplierEffect(50, 2));

        assertEquals(4, lasting.getBlades());
        assertEquals(20, lasting.getBlood());
        assertEquals(60, lasting.getVault());
    }

    @Test
    void theBloodNeverExceedsItsCap() {
        lasting.addBlood(lasting.getMaxBlood() - 10);
        lasting.addBlood(500);
        assertEquals(lasting.getMaxBlood(), lasting.getBlood(), "le surplus de soin est perdu au-delà du plafond");

        lasting.addBlood(Integer.MAX_VALUE);
        assertEquals(lasting.getMaxBlood(), lasting.getBlood(), "pas de débordement");

        lasting.consumeBlood();
        lasting.addBlood(60_000);
        prepare(new GainsMultiplierEffect(50, 2));
        assertEquals(lasting.getMaxBlood(), lasting.getBlood(), "le Pot de Lutin ne dépasse pas non plus le plafond");
    }

    // --- Échoppe -----------------------------------------------------------

    private static Card corruption() {
        return new Card("corruption", "Corruption", "x.png", List.of(new CorruptionEffect(3)), null, 1);
    }

    private static GameController shopController(int deckSize) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < deckSize; i++) deck.add(new Card("c" + i, "c" + i, "x.png", List.of(), null, 1));
        return new GameController(() -> new ArrayList<>(deck), id -> corruption(), Map.of("corruption", 2000));
    }

    @Test
    void buyingNeedsEnoughGains() {
        GameController controller = shopController(10);
        controller.getGameState().getPlayer().addGains(1999);

        assertNull(controller.buy(controller.getShopOffers().get(0)));
        assertEquals(1999, controller.getGameState().getPlayer().getGains());
    }

    @Test
    void aBoughtCardLandsOnTheTableAndStaysForTheNextDraw() {
        GameController controller = shopController(10);
        Player buyer = controller.getGameState().getPlayer();
        buyer.addGains(2500);

        GameController.Purchase purchase = controller.buy(controller.getShopOffers().get(0));

        assertTrue(purchase.addedToHand());
        assertEquals(500, buyer.getGains());
        controller.drawCards();
        assertTrue(buyer.getCurrentHand().contains(purchase.card()), "la pioche ne défausse pas la carte achetée");
        assertEquals(1 + GameController.DEFAULT_DRAW_COUNT, buyer.getCurrentHand().size());
    }

    @Test
    void aBoughtCardGoesToTheDeckWhenTheTableIsFull() {
        GameController controller = shopController(20);
        Player buyer = controller.getGameState().getPlayer();
        buyer.draw(Player.MAX_HAND_SIZE);
        buyer.addGains(2000);

        GameController.Purchase purchase = controller.buy(controller.getShopOffers().get(0));

        assertFalse(purchase.addedToHand());
        assertTrue(buyer.getDeck().getCards().contains(purchase.card()));
    }
}
