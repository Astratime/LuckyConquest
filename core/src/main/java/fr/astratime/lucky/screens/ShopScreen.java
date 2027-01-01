package fr.astratime.lucky.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import fr.astratime.lucky.LuckyGame;
import fr.astratime.lucky.assets.CardTextures;
import fr.astratime.lucky.assets.EnemyTextures;
import fr.astratime.lucky.assets.Fonts;
import fr.astratime.lucky.assets.Palette;
import fr.astratime.lucky.assets.VolumeSound;
import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.RankBonus;
import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.enemy.EnemyKind;
import fr.astratime.lucky.entities.exploration.Place;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.loaders.CardLoader;
import fr.astratime.lucky.progress.Cosmetic;
import fr.astratime.lucky.progress.PlayerProfile;
import fr.astratime.lucky.progress.Money;
import fr.astratime.lucky.progress.Rank;
import fr.astratime.lucky.progress.ReelShop;
import fr.astratime.lucky.progress.TableSort;
import fr.astratime.lucky.views.CardDetailOverlay;
import fr.astratime.lucky.views.CasinoButtons;
import fr.astratime.lucky.views.CosmeticPreview;
import fr.astratime.lucky.views.GuideOverlay;
import fr.astratime.lucky.views.SidePanel;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Boutique : le joueur y dépense les pièces gagnées dans les donjons de
 * l'Exploration (voir {@link PlayerProfile#getCoins()}) et ses Lingots. Cinq onglets :
 * <ul>
 *   <li>« Rang » : les {@link Rank rangs}, achetés dans l'ordre, qui augmentent
 *       les PV et les rouleaux du joueur ;</li>
 *   <li>« Cartes » : des exemplaires de cartes (cards/decks/boutique.json), qui
 *       rejoignent sa collection, puis la Table du croupier ;</li>
 *   <li>« Rouleau » : de nouveaux rouleaux ({@link ReelShop}), à placer dans sa
 *       machine à la Table du croupier ;</li>
 *   <li>« Cosmétiques » : dos de cartes, tapis et machine ({@link Cosmetic}), sans
 *       effet en combat ; certains se débloquent par les succès ou le bestiaire,
 *       les autres s'achètent. Un cosmétique possédé s'habille avec « Choisir ».</li>
 *   <li>« Banque » : change les pièces en Lingots (1 Lingot = 1 milliard) et l'inverse.</li>
 * </ul>
 * Un clic choisit un article ; « Acheter » le paie. Échap ou « Retour » ramène au menu principal.
 */
public class ShopScreen extends CasinoMenuScreen {

    /** Onglets de la boutique. */
    enum Tab { RANG("Rang"), CARTES("Cartes"), ROULEAU("Rouleau"), COSMETIQUES("Cosmétiques"), BANQUE("Banque");
        final String label;
        Tab(String label) { this.label = label; }
    }

    private static final String PURCHASE_SOUND = "sounds/shop/purchase.ogg";
    private static final String REFUSE_SOUND   = "sounds/coins/loss.ogg";

    private static final float TITLE_TOP    = 90f;
    private static final float TABS_TOP     = 175f;
    private static final float PANEL_TOP    = 220f;
    private static final float BOTTOM_SPACE = 190f;
    private static final float PANEL_PAD    = 30f;
    private static final float COIN_SIZE    = 64f;
    private static final float CARD_WIDTH   = 110f;
    private static final float CARD_HEIGHT  = 154f;   // images 480 x 672
    private static final float REEL_WIDTH   = 144f;
    private static final float REEL_HEIGHT  = 120f;
    private static final float COSMETIC_SIZE = 120f;
    /** Largeur du nom de la sorte, à gauche de sa ligne de cosmétiques. */
    private static final float COSMETIC_HEAD = 280f;
    private static final float CELL_GAP     = 22f;
    private static final float HOVER_SCALE  = 1.06f;
    private static final Color SELECTED     = Palette.GOLD;
    private static final Color DIMMED       = new Color(0.55f, 0.55f, 0.55f, 1f);
    private static final Color REFUSED      = new Color(1f, 0.45f, 0.45f, 1f);

    private final PlayerProfile   profile;
    /** Première visite : le Croupier présente l'écran. */
    private final FirstVisitGuide firstVisit;
    private final CardTextures    cardTextures = assets.cardTextures();
    private final Sound           purchaseSound;
    private final Sound           refuseSound;
    private final BitmapFont      coinsFont = Fonts.jersey(52, Palette.GOLD, 4f, Palette.TEXT_SHADE);
    private final BitmapFont      headFont  = Fonts.jersey(40, Palette.GOLD, 3f, Palette.TEXT_SHADE);
    private final BitmapFont      bodyFont  = Fonts.jersey(28, Palette.CREAM, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      smallFont = Fonts.jersey(24, Color.WHITE, 2f, Palette.TEXT_SHADE);

    /** Images des rouleaux. */
    private final Map<Symbol, Texture> reelTextures = new EnumMap<>(Symbol.class);
    /** Cartes en vente, une instance de chaque, et leur prix. */
    private final List<Card> cards = new ArrayList<>();
    private final Map<String, Long> cardPrices;
    /** Cartes des rois : le roi à vaincre {@link PlayerProfile#KING_CARD_WINS} fois pour que sa carte se vende. */
    private final Map<String, EnemyKind> kingCards;
    /** Cartes réservées à l'Exploration difficile : le lieu à y vider avant de les acheter. */
    private final Map<String, Place> hardGates;

    private final Image      coin;
    private final Label      coins;
    private final List<TextButton> tabButtons = new ArrayList<>();
    /** Pastille sur les onglets et les articles qu'on peut acheter avec ce qu'on a (2026-12-02). */
    private final Texture      dotTexture = newDotTexture();
    private final List<Image>  tabDots = new ArrayList<>();
    private static final Color AFFORDABLE = new Color(0.55f, 1f, 0.45f, 1f);
    private static final float DOT_SIZE = 18f;
    private final Image      panel;
    private final Table      content = new Table();
    private final ScrollPane scroll;
    private final Label      detailTitle;
    private final Label      detailText;
    private final TextButton buyButton;
    private final TextButton backButton;
    /** Rejoue la présentation du Croupier. */
    private final TextButton tutorialButton;
    /** Bouton « Tri » des onglets Cartes et Rouleau. */
    private final TextButton sortButton;
    private TableSort.ShopSort shopSort = TableSort.ShopSort.SHOP;
    /** Fiche détaillée d'une carte ou d'un rouleau (clic droit). */
    private final CardDetailOverlay detail;

    private Tab     tab = Tab.RANG;
    /** Article choisi, à acheter avec « Acheter » ({@code null} : aucun). */
    private Offer   selected;
    /** L'offre du Prestige affichée dans l'onglet Rang, ou {@code null}. */
    private Offer   prestigeOffer;
    /** {@code true} après un premier clic sur « Prestige » : le second le confirme. */
    private boolean prestigeArmed;
    /** Le Croupier qui prévient avant le Prestige (pièces et rangs remis à 0). */
    private final Texture      croupierPortrait = EnemyTextures.newCroupierPortrait();
    private final GuideOverlay warningGuide;
    /** Acteur de l'article choisi, mis en valeur. */
    private Actor   selectedActor;
    /** Cosmétique choisi dans l'onglet « Cosmétiques » ({@code null} : aucun) : « Acheter » ou « Choisir ». */
    private Cosmetic selectedCosmetic;
    /** Aperçus des cosmétiques (leurs images). */
    private final CosmeticPreview cosmeticPreview = new CosmeticPreview();
    /** Ligne d'état de chaque cosmétique affiché, pour le choisir de nouveau après un achat. */
    private final Map<Cosmetic, Label> cosmeticLabels = new EnumMap<>(Cosmetic.class);
    /** Cadre doré autour de l'aperçu du cosmétique choisi. */
    private Image cosmeticFrame;

    /**
     * Article de la boutique.
     *
     * @param name      nom affiché
     * @param text      description et état (déjà possédé…)
     * @param price     prix, en pièces
     * @param blocked   pourquoi il ne peut pas être acheté (hors manque de pièces), ou {@code null}
     * @param purchase  achète l'article (vrai si l'achat a eu lieu)
     */
    private record Offer(String name, String text, long price, Supplier<String> blocked, BooleanSupplier purchase) { }

    public ShopScreen(LuckyGame luckyGame) {
        super(luckyGame, Lang.t("BOUTIQUE"), 84, 0.65f);
        this.profile   = luckyGame.getProfile();
        purchaseSound = new VolumeSound(Gdx.audio.newSound(Gdx.files.internal(PURCHASE_SOUND)), assets.audio);
        refuseSound   = new VolumeSound(Gdx.audio.newSound(Gdx.files.internal(REFUSE_SOUND)), assets.audio);

        for (Symbol symbol : ReelShop.getPrices().keySet()) {
            reelTextures.put(symbol, new Texture(Gdx.files.internal(symbol.getAssetPath())));
        }
        cardPrices = CardLoader.loadBoutique();
        kingCards  = CardLoader.loadKingCards();
        hardGates  = CardLoader.loadHardGates();
        Function<String, Card> factory = CardLoader.cardFactory();
        for (String id : cardPrices.keySet()) cards.add(factory.apply(id));
        TextureRegionDrawable pixel = new TextureRegionDrawable(new TextureRegion(hud.pixel));
        coin = new Image(new TextureRegionDrawable(new TextureRegion(hud.coin)));
        coin.setSize(COIN_SIZE, COIN_SIZE);
        coins = new Label("", new Label.LabelStyle(coinsFont, Color.WHITE));
        for (Tab each : Tab.values()) {
            TextButton button = buttons.create(Lang.t(each.label), clickSound, () -> showTab(each));
            tabButtons.add(button);
            Image dot = new Image(dotTexture);
            dot.setSize(DOT_SIZE, DOT_SIZE);
            dot.setTouchable(Touchable.disabled);
            dot.setVisible(false);
            tabDots.add(dot);
        }
        panel = new Image(hud.panelDrawable());
        panel.setTouchable(Touchable.disabled);
        scroll = new ScrollPane(content);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        detailTitle = new Label("", new Label.LabelStyle(headFont, Color.WHITE));
        detailText  = new Label("", new Label.LabelStyle(bodyFont, Color.WHITE));
        detailText.setWrap(true);
        buyButton  = buttons.createAction(Lang.t("Acheter"), clickSound, this::onBuy);
        backButton = buttons.create(Lang.t("Retour"), clickSound, this::onBack);
        tutorialButton = buttons.create(Lang.t("Tutoriel"), clickSound, this::replayGuide);
        sortButton = buttons.create(sortText(), clickSound, this::nextSort);
        stage.addActor(coin);
        stage.addActor(coins);
        tabButtons.forEach(stage::addActor);
        tabDots.forEach(stage::addActor);
        stage.addActor(panel);
        stage.addActor(scroll);
        stage.addActor(detailTitle);
        stage.addActor(detailText);
        stage.addActor(buyButton);
        stage.addActor(backButton);
        stage.addActor(tutorialButton);
        stage.addActor(sortButton);
        detail = new CardDetailOverlay(stage, hud, null, CARD_WIDTH, CARD_HEIGHT);
        stage.addActor(detail.getActor());
        reveal();

        showTab(Tab.RANG);
        firstVisit = new FirstVisitGuide(stage, hud, clickSound, profile, PlayerProfile.GUIDE_SHOP, this::guideSteps);
        warningGuide = new GuideOverlay(hud, croupierPortrait);
        stage.addActor(warningGuide);
        fade.toFront();
    }

    /**
     * Le Croupier présente la boutique et ses trois onglets, et fait choisir un
     * article au joueur (sans l'acheter : ses pièces restent à lui).
     */
    private List<GuideOverlay.Step> guideSteps() {
        List<GuideOverlay.Step> steps = new ArrayList<>();
        steps.add(GuideOverlay.Step.say(Lang.t("La Boutique. Tes pièces s'y dépensent. Seuls les combats d'Exploration en rapportent."),
            () -> GuideOverlay.boundsOf(coin).merge(GuideOverlay.boundsOf(coins))).onStart(() -> showTab(Tab.RANG)));
        steps.add(GuideOverlay.Step.say(Lang.t("Cinq onglets : Rang, Cartes, Rouleau, Cosmétiques et Banque."), this::tabsBounds));
        steps.add(GuideOverlay.Step.say(Lang.t("Onglet Rang. Un rang te rend plus fort dans tous les combats. Ils s'achètent dans l'ordre ; "
            + "chacun remplace le précédent."), () -> GuideOverlay.boundsOf(panel)));
        steps.add(GuideOverlay.Step.say(Lang.t("Tous les rangs achetés, le Prestige t'attend : tu repars sans rang ni pièces, "
            + "mais plus fort pour toujours."), () -> GuideOverlay.boundsOf(panel)));
        steps.add(GuideOverlay.Step.action(Lang.t("Ouvre l'onglet Cartes."),
            () -> GuideOverlay.boundsOf(tabButtons.get(Tab.CARTES.ordinal())), () -> tab == Tab.CARTES));
        steps.add(GuideOverlay.Step.action(Lang.t("Clique sur une carte pour la choisir."),
            () -> GuideOverlay.boundsOf(panel), () -> tab == Tab.CARTES && selected != null));
        steps.add(GuideOverlay.Step.say(Lang.t("Son prix et son effet s'affichent ici. Acheter la paie : elle rejoint ta collection. Clic droit "
            + "sur un article : sa fiche complète."), this::detailBounds));
        steps.add(GuideOverlay.Step.say(Lang.t("Les cartes les plus fortes s'ouvrent quand tu vides un lieu en mode difficile."),
            () -> GuideOverlay.boundsOf(panel)));
        steps.add(GuideOverlay.Step.action(Lang.t("Ouvre l'onglet Rouleau."),
            () -> GuideOverlay.boundsOf(tabButtons.get(Tab.ROULEAU.ordinal())), () -> tab == Tab.ROULEAU));
        steps.add(GuideOverlay.Step.say(Lang.t("Un rouleau acheté se place dans ta machine, à la Table du croupier."),
            () -> GuideOverlay.boundsOf(panel)));
        steps.add(GuideOverlay.Step.say(Lang.t("Onglet Cosmétiques : le dos de tes cartes, ton tapis et ta machine. "
            + "Ils ne changent rien aux combats."), () -> GuideOverlay.boundsOf(tabButtons.get(Tab.COSMETIQUES.ordinal()))));
        steps.add(GuideOverlay.Step.say(Lang.t("Onglet Banque : un Lingot vaut un milliard de pièces. Les gros achats se paient en "
            + "Lingots ; change tes pièces ici, ou laisse l'achat le faire pour toi."),
            () -> GuideOverlay.boundsOf(tabButtons.get(Tab.BANQUE.ordinal()))));
        return steps;
    }

    private Rectangle tabsBounds() {
        Rectangle bounds = GuideOverlay.boundsOf(tabButtons.get(0));
        for (TextButton button : tabButtons) bounds.merge(GuideOverlay.boundsOf(button));
        return bounds;
    }

    /** La fiche de l'article choisi, sous le panneau, et le bouton « Acheter ». */
    private Rectangle detailBounds() {
        return GuideOverlay.boundsOf(detailTitle).merge(GuideOverlay.boundsOf(detailText)).merge(GuideOverlay.boundsOf(buyButton));
    }

    /** Bouton « Tutoriel » : le Croupier présente la boutique de nouveau. */
    private void replayGuide() {
        firstVisit.replay();
        fade.toFront();
    }

    // -------------------------------------------------------------------------
    // Onglets
    // -------------------------------------------------------------------------

    /** Affiche l'onglet {@code shown} : son contenu, et l'onglet mis en valeur. */
    private void showTab(Tab shown) {
        tab = shown;
        for (int i = 0; i < tabButtons.size(); i++) {
            tabButtons.get(i).setColor(Tab.values()[i] == shown ? Color.WHITE : DIMMED);
        }
        select(null, null);
        content.clearChildren();
        sortButton.setVisible(shown == Tab.CARTES || shown == Tab.ROULEAU);
        switch (shown) {
            case RANG    -> buildRanks();
            case CARTES  -> buildGrid(cardCells());
            case ROULEAU -> buildGrid(reelCells());
            case COSMETIQUES -> buildCosmetics();
            case BANQUE  -> buildBank();
        }
        refreshCoins();
        layout();
        scroll.setScrollY(0f);
    }

    /** @return le texte du bouton « Tri ». */
    private String sortText() {
        return Lang.f("Tri : {0}", shopSort.getLabel());
    }

    /** Bouton « Tri » : passe au tri suivant et remplit de nouveau l'onglet (Cartes ou Rouleau). */
    private void nextSort() {
        shopSort = shopSort.next();
        buttons.setText(sortButton, sortText());
        float scrollY = scroll.getScrollY();
        showTab(tab);
        scroll.layout();
        scroll.setScrollY(Math.min(scrollY, scroll.getMaxY()));
    }

    /**
     * Onglet « Banque » (Astra, 2026-11-26) : change les pièces en Lingots (1 Lingot = 1 milliard de pièces) et
     * l'inverse, sans frais. Un article de 10 milliards ou plus se paie en Lingots ; s'il en manque, l'achat
     * convertit tout seul le nécessaire.
     */
    private void buildBank() {
        content.top().left();
        Label header = new Label(Lang.f("Tu as {0}.", profile.formatWealth()), new Label.LabelStyle(headFont, Color.WHITE));
        content.add(header).left().padBottom(8f).row();
        Label rule = new Label(Lang.f("1 Lingot vaut {0} pièces. Les articles de {1} Lingots ou plus se paient en Lingots ; "
            + "s'il t'en manque, l'achat convertit tes pièces tout seul.", Money.formatCoins(Money.INGOT_VALUE),
            Money.INGOT_THRESHOLD / Money.INGOT_VALUE), new Label.LabelStyle(bodyFont, Color.WHITE));
        rule.setWrap(true);
        content.add(rule).growX().left().padBottom(16f).row();
        long convertible = profile.convertibleIngots();
        bankRow(Lang.t("Pièces en Lingots"), convertible > 0
            ? Lang.f("Change {0} en {1}. Le reste, sous un milliard, reste en pièces.",
                Lang.n(convertible * Money.INGOT_VALUE, "{0} pièce", "{0} pièces",
                    Money.formatCoins(convertible * Money.INGOT_VALUE)),
                Lang.n(convertible, "{0} Lingot", "{0} Lingots", Money.formatCoins(convertible)))
            : Lang.f("Il faut au moins {0} pièces pour un Lingot.", Money.formatCoins(Money.INGOT_VALUE)),
            () -> profile.convertibleIngots() > 0 ? null : Lang.t("Pas assez de pièces pour un Lingot."),
            () -> profile.convertToIngots(profile.convertibleIngots()));
        for (long count : new long[] {1, 10, 100}) {
            bankRow(Lang.n(count, "{0} Lingot en pièces", "{0} Lingots en pièces", Money.formatCoins(count)),
                Lang.f("Change {0} en {1}.", Lang.n(count, "{0} Lingot", "{0} Lingots", Money.formatCoins(count)),
                    Lang.n(count * Money.INGOT_VALUE, "{0} pièce", "{0} pièces",
                        Money.formatCoins(count * Money.INGOT_VALUE))),
                () -> profile.getIngots() >= count ? null : Lang.t("Pas assez de Lingots."),
                () -> profile.convertToCoins(count));
        }
    }

    /** Une ligne de l'onglet « Banque » : un clic la choisit, « Convertir » la fait. */
    private void bankRow(String title, String text, Supplier<String> blocked, BooleanSupplier convert) {
        Table row = new Table();
        row.setTouchable(Touchable.enabled);
        row.setBackground(hud.insetDrawable());
        row.pad(14f, 22f, 14f, 22f);
        Label name = new Label(title, new Label.LabelStyle(headFont, Color.WHITE));
        Label body = new Label(text, new Label.LabelStyle(bodyFont, Color.WHITE));
        body.setWrap(true);
        row.add(name).width(420f).left();
        row.add(body).growX().left();
        if (blocked.get() != null) row.setColor(DIMMED);
        Offer offer = new Offer(title, text, 0, blocked, convert);
        row.addListener(selectOnClick(offer, row));
        content.add(row).growX().padBottom(10f).row();
    }

    /** Onglet « Rang » : une ligne par rang ; seul le suivant peut être choisi. */
    private void buildRanks() {
        content.top().left();
        Rank current = profile.getRank(), next = profile.getNextRank();
        Rank active = profile.getActiveRank();
        String headerText = current == null ? Lang.t("Tu n'as pas encore de rang.")
            : active == current ? Lang.f("Ton rang : {0}", current.getTitle())
            : Lang.f("Ton rang : {0}. Tu joues avec : {1} (Table du croupier).", current.getTitle(),
                active == null ? Lang.t("Sans rang") : active.getTitle());
        if (profile.getPrestige() > 0) {
            headerText += "   " + Lang.f("Prestige {0}", PlayerProfile.prestigeNumeral(profile.getPrestige()));
            if (profile.getActivePrestige() != profile.getPrestige()) {
                headerText += " " + Lang.f("(tu joues : {0})", profile.getActivePrestige() == 0 ? Lang.t("Sans Prestige")
                    : PlayerProfile.prestigeNumeral(profile.getActivePrestige()));
            }
        }
        Label header = new Label(headerText,
            new Label.LabelStyle(headFont, Color.WHITE));
        content.add(header).left().colspan(3).padBottom(16f).row();
        for (Rank rank : Rank.values()) {
            boolean owned = current != null && rank.ordinal() <= current.ordinal();
            Table row = new Table();
            row.setTouchable(Touchable.enabled);
            row.setBackground(hud.insetDrawable());
            row.pad(14f, 22f, 14f, 22f);
            Label name = new Label(rank.getTitle(), new Label.LabelStyle(headFont, Color.WHITE));
            Label text = new Label(rank.getDescription() + "\n" + rank.getBonusText(),
                new Label.LabelStyle(bodyFont, Color.WHITE));
            text.setWrap(true);
            Label state = new Label(owned ? Lang.t("Acquis")
                : Money.formatPrice(rank.getPrice(profile.getPrestige())),
                new Label.LabelStyle(bodyFont, Color.WHITE));
            state.setAlignment(Align.right);
            row.add(name).width(330f).left();
            row.add(text).growX().left().padRight(20f);
            row.add(state).width(230f).right();
            if (owned) row.setColor(SELECTED);
            else if (rank != next) row.setColor(DIMMED);
            content.add(row).growX().padBottom(10f).row();
            if (rank == next) {
                Offer offer = new Offer(rank.getTitle(), rank.getDescription() + " " + rank.getBonusText(),
                    rank.getPrice(profile.getPrestige()), () -> null, profile::buyNextRank);
                row.addListener(selectOnClick(offer, row));
                select(offer, row);
            }
        }
        prestigeOffer = null;
        prestigeArmed = false;
        if (next == null && profile.canPrestige()) {
            content.add(prestigeRow()).growX().padTop(10f).padBottom(10f).row();
        } else if (next == null && profile.missingPrestigeSeal() != null) {
            showDetail(Lang.t("Tous les rangs sont acquis."), Lang.f("Prestige {0} : vide d'abord les 4 donjons de {1} "
                + "en Exploration difficile.", PlayerProfile.prestigeNumeral(profile.getPrestige() + 1),
                profile.missingPrestigeSeal().getName()));
        } else if (next == null) {
            showDetail(Lang.t("Tous les rangs sont acquis."), profile.getPrestige() >= PlayerProfile.MAX_PRESTIGE
                ? Lang.t("Prestige X : tu as tout atteint. Les tables se lèvent sur ton passage.")
                : Lang.t("Tu es une légende. Les tables murmurent ton nom."));
        }
    }

    /**
     * Ligne du Prestige, une fois tous les rangs achetés : le joueur rend ses rangs
     * pour un bonus permanent. Elle est choisie d'office ; l'achat demande deux clics.
     */
    private Table prestigeRow() {
        int level = profile.getPrestige() + 1;
        String bonus = Lang.f("PV, attaque et défense {0}, gains +{1} %, pour toujours (rang compris).",
            PlayerProfile.prestigeFactorText(level), level * RankBonus.PRESTIGE_PERCENT);
        Table row = new Table();
        row.setTouchable(Touchable.enabled);
        row.setBackground(hud.insetDrawable());
        row.pad(14f, 22f, 14f, 22f);
        Label name = new Label(Lang.f("Prestige {0}", PlayerProfile.prestigeNumeral(level)),
            new Label.LabelStyle(headFont, Palette.GOLD));
        Label text = new Label(Lang.t("Rends tous tes rangs et rachète-les dans l'ordre, à leurs prix de Prestige.") + "\n" + bonus,
            new Label.LabelStyle(bodyFont, Color.WHITE));
        text.setWrap(true);
        Label state = new Label(Lang.t("Gratuit"), new Label.LabelStyle(bodyFont, Color.WHITE));
        state.setAlignment(Align.right);
        row.add(name).width(330f).left();
        row.add(text).growX().left().padRight(20f);
        row.add(state).width(230f).right();
        prestigeOffer = new Offer(Lang.f("Prestige {0}", PlayerProfile.prestigeNumeral(level)),
            Lang.t("Tu repars sans rang et sans pièces. Tu gardes tes cartes, tes rouleaux, tes decks et ta progression.")
                + " " + bonus, 0L, () -> null, profile::ascend);
        row.addListener(selectOnClick(prestigeOffer, row));
        select(prestigeOffer, row);
        return row;
    }

    /** Onglet « Cartes » : chaque carte en vente, son prix et les exemplaires possédés. */
    private List<Group> cardCells() {
        List<Group> cells = new ArrayList<>();
        for (Card card : TableSort.sortShopCards(cards, cardPrices, shopSort)) {
            long price = cardPrices.get(card.getId());
            EnemyKind king = kingCards.get(card.getId());
            if (king != null && !profile.isKingCardOpen(king)) {
                cells.add(lockedKingCell(card, king, price));
                continue;
            }
            Place gate = hardGates.get(card.getId());
            if (!profile.isHardGateOpen(gate)) {
                cells.add(lockedHardCell(card, gate, price));
                continue;
            }
            int owned = profile.getOwnedCopies(card.getId());
            Offer offer = new Offer(card.getName(), Lang.f("{0}\nPossédées : {1} / {2}.",
                card.getDescription(), owned, PlayerProfile.MAX_COPIES), price,
                () -> profile.getOwnedCopies(card.getId()) >= PlayerProfile.MAX_COPIES
                    ? Lang.f("Tu as déjà {0} exemplaires.", PlayerProfile.MAX_COPIES) : null,
                () -> profile.buyCard(card.getId(), price));
            Group cardCell = cell(new TextureRegion(cardTextures.get(card)), CARD_WIDTH, CARD_HEIGHT,
                Money.priceTag(price), owned + " / " + PlayerProfile.MAX_COPIES,
                owned >= PlayerProfile.MAX_COPIES, offer,
                () -> detail.showForSale(card, cardTextures.get(card), Money.formatPrice(price)));
            if (owned < PlayerProfile.MAX_COPIES && profile.canAfford(price)) markAffordable(cardCell);
            cells.add(cardCell);
        }
        return cells;
    }

    /**
     * Carte d'un roi pas encore assez vaincu : grisée, avec ses victoires ; sa fiche se lit, elle ne s'achète pas.
     */
    private Group lockedKingCell(Card card, EnemyKind king, long price) {
        int wins = profile.getKingWins(king);
        String goal = Lang.f("{0} : {1} / {2} victoires", king.getDisplayName(), wins, PlayerProfile.KING_CARD_WINS);
        String why = Lang.f("Bats {0} {1} fois en Exploration pour acheter sa carte.", king.getDisplayName(),
            PlayerProfile.KING_CARD_WINS);
        Offer offer = new Offer(card.getName(), Lang.f("{0}\n{1}\n{2}", card.getDescription(), goal, why), price,
            () -> why, () -> false);
        return cell(new TextureRegion(cardTextures.get(card)), CARD_WIDTH, CARD_HEIGHT,
            Money.priceTag(price), wins + " / " + PlayerProfile.KING_CARD_WINS, true, offer,
            () -> detail.showForSale(card, cardTextures.get(card), goal));
    }

    /** @return pourquoi un article réservé au difficile ne s'achète pas encore. */
    private static String hardGateReason(Place gate) {
        String name = gate.getName();
        name = name.isEmpty() ? name : Character.toLowerCase(name.charAt(0)) + name.substring(1);
        return Lang.f("Vide {0} en Exploration difficile pour l'acheter.", name);
    }

    /** @return la ligne d'objectif d'un article réservé au difficile. */
    private static String hardGateGoal(Place gate) {
        return Lang.f("Exploration difficile : {0}", gate.getName());
    }

    /**
     * Carte réservée à l'Exploration difficile, lieu pas encore vidé : grisée, avec le lieu à vider ; sa fiche se lit,
     * elle ne s'achète pas.
     */
    private Group lockedHardCell(Card card, Place gate, long price) {
        String goal = hardGateGoal(gate);
        String why = hardGateReason(gate);
        Offer offer = new Offer(card.getName(), Lang.f("{0}\n{1}", why, card.getDescription()), price,
            () -> why, () -> false);
        return cell(new TextureRegion(cardTextures.get(card)), CARD_WIDTH, CARD_HEIGHT,
            Money.priceTag(price), Lang.t("Difficile"), true, offer,
            () -> detail.showForSale(card, cardTextures.get(card), goal));
    }

    /** Onglet « Rouleau » : chaque rouleau en vente, son effet et son prix. */
    private List<Group> reelCells() {
        List<Group> cells = new ArrayList<>();
        Map<Symbol, Long> reelPrices = ReelShop.getPrices();
        for (Symbol symbol : TableSort.sortShopReels(new ArrayList<>(reelPrices.keySet()), reelPrices, shopSort)) {
            long price = reelPrices.get(symbol);
            boolean owned = profile.ownsReel(symbol);
            Place gate = ReelShop.getHardGate(symbol);
            if (!owned && !profile.isHardGateOpen(gate)) {
                String goal = hardGateGoal(gate);
                String why = hardGateReason(gate);
                Offer locked = new Offer(symbol.getDisplayName(), Lang.f("{0}\n{1}", why, ReelShop.describe(symbol)), price, () -> why, () -> false);
                cells.add(cell(new TextureRegion(reelTextures.get(symbol)), REEL_WIDTH, REEL_HEIGHT,
                    Money.priceTag(price), Lang.t("Difficile"), true, locked,
                    () -> detail.showReel(symbol.getDisplayName(), new TextureRegion(reelTextures.get(symbol)),
                        ReelShop.describe(symbol), Money.formatPrice(price), goal)));
                continue;
            }
            Offer offer = new Offer(symbol.getDisplayName(), ReelShop.describe(symbol) + "\n"
                + (owned ? Lang.t("Déjà dans ta collection de rouleaux.") : Lang.t("À placer dans ta machine, à la Table du croupier.")),
                price, () -> profile.ownsReel(symbol) ? Lang.t("Tu possèdes déjà ce rouleau.") : null,
                () -> profile.buyReel(symbol, price));
            Group reelCell = cell(new TextureRegion(reelTextures.get(symbol)), REEL_WIDTH, REEL_HEIGHT,
                Money.priceTag(price), owned ? Lang.t("Possédé") : symbol.getDisplayName(), owned, offer,
                () -> detail.showReel(symbol.getDisplayName(), new TextureRegion(reelTextures.get(symbol)),
                    ReelShop.describe(symbol), Money.formatPrice(price),
                    profile.ownsReel(symbol) ? Lang.t("Possédé") : Lang.t("Pas encore acheté")));
            if (!owned && profile.canAfford(price)) markAffordable(reelCell);
            cells.add(reelCell);
        }
        return cells;
    }

    /** Case d'un article : son image, son prix et une ligne d'état. Un clic le choisit, un clic droit montre sa fiche. */
    private Group cell(TextureRegion region, float width, float height, String price, String state, boolean owned,
                       Offer offer, Runnable onInspect) {
        Image image = new Image(new TextureRegionDrawable(region));
        image.setSize(width, height);
        return cell(image, width, height, price, state, owned ? DIMMED : Color.WHITE,
            label -> select(offer, label), onInspect);
    }

    /**
     * Case d'un article : son image ({@code visual}, de taille {@code width} x {@code height}), une ligne dorée
     * (prix ou état) et une ligne en dessous. Un clic le choisit ({@code onSelect} reçoit la ligne dorée,
     * mise en valeur), un clic droit montre sa fiche ({@code onInspect}, {@code null} : aucune).
     */
    private Group cell(Actor visual, float width, float height, String price, String state, Color tint,
                       Consumer<Label> onSelect, Runnable onInspect) {
        Group cell = new Group();
        cell.setSize(Math.max(width, 150f), height + 64f);
        Group holder = new Group();
        holder.setSize(width, height);
        holder.setPosition((cell.getWidth() - width) / 2f, 64f);
        holder.setOrigin(Align.center);
        holder.setTransform(true);
        visual.setPosition(0f, 0f);
        holder.addActor(visual);
        holder.setColor(tint);
        Label priceLabel = new Label(price, new Label.LabelStyle(smallFont, Palette.GOLD));
        priceLabel.setAlignment(Align.center);
        priceLabel.setBounds(0f, 32f, cell.getWidth(), 28f);
        SidePanel.fitWidth(priceLabel, cell.getWidth() - 6f); // les prix du difficile (ex : 20 000 000 000 000)
        Label stateLabel = new Label(state, new Label.LabelStyle(smallFont, Color.WHITE));
        stateLabel.setAlignment(Align.center);
        stateLabel.setBounds(0f, 2f, cell.getWidth(), 28f);
        cell.addActor(holder);
        cell.addActor(priceLabel);
        cell.addActor(stateLabel);
        cell.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (button != Input.Buttons.RIGHT || onInspect == null) return false;
                clickSound.play();
                onSelect.accept(priceLabel);
                onInspect.run();
                return true;
            }
        });
        cell.addListener(new ClickListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer != -1) return;
                holder.clearActions();
                holder.addAction(Actions.scaleTo(HOVER_SCALE, HOVER_SCALE, 0.1f, Interpolation.pow2Out));
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                if (pointer != -1) return;
                holder.clearActions();
                holder.addAction(Actions.scaleTo(1f, 1f, 0.1f, Interpolation.pow2Out));
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                clickSound.play();
                onSelect.accept(priceLabel);
            }
        });
        return cell;
    }

    private ClickListener selectOnClick(Offer offer, Actor actor) {
        return new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                clickSound.play();
                select(offer, actor);
            }
        };
    }

    /**
     * Onglet « Cosmétiques » : une ligne par sorte (dos de cartes, tapis, machine), son nom à gauche, puis
     * l'aperçu de chaque style et son état : choisi, possédé, l'objectif à atteindre (succès, bestiaire) ou son prix.
     */
    private void buildCosmetics() {
        content.top().left();
        cosmeticLabels.clear();
        cosmeticFrame = new Image(hud.insetDrawable());
        cosmeticFrame.setColor(Palette.GOLD);
        cosmeticFrame.setTouchable(Touchable.disabled);
        for (Cosmetic.Kind kind : Cosmetic.Kind.values()) {
            Label header = new Label(kind.getLabel(), new Label.LabelStyle(headFont, Color.WHITE));
            header.setWrap(true);
            content.add(header).width(COSMETIC_HEAD).left();
            for (Cosmetic cosmetic : Cosmetic.values()) {
                if (cosmetic.getKind() != kind) continue;
                boolean owned = profile.ownsCosmetic(cosmetic);
                Group cell = cell(cosmeticPreview.build(cosmetic, COSMETIC_SIZE, COSMETIC_SIZE), COSMETIC_SIZE,
                    COSMETIC_SIZE, cosmeticState(cosmetic), cosmetic.getName(), owned ? Color.WHITE : DIMMED,
                    label -> selectCosmetic(cosmetic, label), null);
                cosmeticLabels.put(cosmetic, (Label) cell.getChildren().get(1));
                content.add(cell).size(cell.getWidth() + 20f, cell.getHeight()).pad(6f, CELL_GAP / 2f, 6f, CELL_GAP / 2f);
            }
            content.row();
        }
    }

    /** @return la ligne d'état d'un cosmétique : choisi, possédé, objectif ou prix. */
    private String cosmeticState(Cosmetic cosmetic) {
        if (profile.getCosmetic(cosmetic.getKind()) == cosmetic) return Lang.t("Choisi");
        if (profile.ownsCosmetic(cosmetic)) return Lang.t("Possédé");
        int[] progress = profile.getCosmeticProgress(cosmetic);
        return switch (cosmetic.getUnlock()) {
            case ACHIEVEMENTS -> Lang.f("Succès : {0} / {1}", progress[0], progress[1]);
            case BESTIARY     -> Lang.f("Bestiaire : {0} / {1}", progress[0], progress[1]);
            case GOLDEN       -> Lang.f("Ennemis dorés : {0} / {1}", progress[0], progress[1]);
            case COINS        -> Money.priceTag(cosmetic.getGoal());
            case DEFAULT      -> "";
        };
    }

    /** @return comment débloquer {@code cosmetic}. */
    private String cosmeticUnlockText(Cosmetic cosmetic) {
        int[] progress = profile.getCosmeticProgress(cosmetic);
        return switch (cosmetic.getUnlock()) {
            case ACHIEVEMENTS -> Lang.f("Se débloque avec {0} succès (tu en as {1}).", progress[1], progress[0]);
            case BESTIARY     -> cosmetic.getGoal() == Cosmetic.Unlock.ALL
                ? Lang.f("Se débloque en vainquant tous les ennemis du bestiaire ({0} / {1}).", progress[0], progress[1])
                : Lang.f("Se débloque en vainquant {0} ennemis du bestiaire ({1} / {0}).", progress[1], progress[0]);
            case GOLDEN       -> cosmetic.getGoal() == Cosmetic.Unlock.ALL
                ? Lang.f("Se débloque en vainquant tous les ennemis dorés ({0} / {1}).", progress[0], progress[1])
                : Lang.f("Se débloque en vainquant {0} ennemis dorés ({1} / {0}).", progress[1], progress[0]);
            case COINS        -> Lang.f("Prix : {0}.", Money.formatPrice(cosmetic.getGoal()));
            case DEFAULT      -> "";
        };
    }

    /**
     * Choisit {@code cosmetic} (sa ligne d'état {@code actor} mise en valeur) et montre son détail. Le bouton
     * devient « Choisir » s'il est possédé (pour l'habiller), reste « Acheter » s'il s'achète, et ne fait
     * rien s'il est déjà habillé ou pas encore débloqué.
     */
    private void selectCosmetic(Cosmetic cosmetic, Actor actor) {
        select(null, null);
        selectedCosmetic = cosmetic;
        selectedActor    = actor;
        if (actor instanceof Label label) label.setColor(Color.WHITE);
        if (actor != null && cosmeticFrame != null) {
            Group cell = actor.getParent();
            Actor holder = cell.getChildren().get(0);
            cosmeticFrame.setBounds(holder.getX() - 8f, holder.getY() - 8f, holder.getWidth() + 16f, holder.getHeight() + 16f);
            cell.addActorAt(0, cosmeticFrame);
        }
        boolean owned = profile.ownsCosmetic(cosmetic);
        boolean worn  = profile.getCosmetic(cosmetic.getKind()) == cosmetic;
        boolean buy   = !owned && cosmetic.getUnlock() == Cosmetic.Unlock.COINS;
        buttons.setText(buyButton, buy ? Lang.t("Acheter") : Lang.t("Choisir"));
        buyButton.setDisabled(worn || (!owned && !buy));
        showDetail(Lang.f("{0} : {1}", cosmetic.getKind().getLabel(), cosmetic.getName()),
            cosmetic.getDescription() + (owned ? "" : "\n" + cosmeticUnlockText(cosmetic)));
    }

    /** Bouton du bas sur un cosmétique : l'habille s'il est possédé, sinon l'achète (puis il est habillé). */
    private void onCosmetic(Cosmetic cosmetic) {
        if (profile.ownsCosmetic(cosmetic)) {
            profile.chooseCosmetic(cosmetic);
            refreshCosmetics(cosmetic);
            detailTitle.setColor(Palette.GOLD);
            return;
        }
        if (cosmetic.getUnlock() != Cosmetic.Unlock.COINS) return;
        if (profile.isAdmin() || !profile.buyCosmetic(cosmetic)) {
            refuseSound.play();
            detailText.setText(profile.isAdmin() ? Lang.t("Achat impossible.") : Lang.f("Il te manque {0}.",
                Money.formatPrice(profile.missing(cosmetic.getGoal()))));
            detailText.setColor(REFUSED);
            return;
        }
        purchaseSound.play();
        refreshCosmetics(cosmetic);
        detailTitle.setText(Lang.f("{0} : acheté !", cosmetic.getName()));
        detailTitle.setColor(Palette.GOLD);
        coin.clearActions();
        coin.addAction(Actions.sequence(Actions.scaleTo(1.2f, 1.2f, 0.08f), Actions.scaleTo(1f, 1f, 0.15f)));
    }

    /** Refait l'onglet « Cosmétiques » (états à jour) sans bouger la grille, et choisit de nouveau {@code cosmetic}. */
    private void refreshCosmetics(Cosmetic cosmetic) {
        float scrollY = scroll.getScrollY();
        showTab(Tab.COSMETIQUES);
        scroll.layout();
        scroll.setScrollY(scrollY);
        selectCosmetic(cosmetic, cosmeticLabels.get(cosmetic));
    }

    /** Range les cases en grille, autant par ligne que la largeur du panneau le permet. */
    private void buildGrid(List<Group> cells) {
        content.top().left();
        float width = gridWidth();
        float cellWidth = cells.isEmpty() ? 1f : cells.get(0).getWidth();
        int columns = Math.max(1, (int) ((width + CELL_GAP) / (cellWidth + CELL_GAP)));
        for (int i = 0; i < cells.size(); i++) {
            Group cell = cells.get(i);
            content.add(cell).size(cell.getWidth(), cell.getHeight()).pad(CELL_GAP / 2f);
            if ((i + 1) % columns == 0) content.row();
        }
    }

    // -------------------------------------------------------------------------
    // Achat
    // -------------------------------------------------------------------------

    /** Choisit {@code offer} (mis en valeur par {@code actor}) et montre son détail. */
    private void select(Offer offer, Actor actor) {
        if (selectedActor != null && selectedActor instanceof Label label) {
            label.setColor(label.getUserObject() instanceof Color own ? own : Palette.GOLD); // un prix achetable reste vert
        }
        selectedCosmetic = null;
        if (cosmeticFrame != null) cosmeticFrame.remove();
        prestigeArmed = false;
        buttons.setText(buyButton, offer != null && offer == prestigeOffer ? Lang.t("Prestige")
            : tab == Tab.BANQUE ? Lang.t("Convertir") : Lang.t("Acheter"));
        selected      = offer;
        selectedActor = actor;
        if (actor instanceof Label label) label.setColor(Color.WHITE);
        if (offer == null) {
            showDetail(tab == Tab.RANG ? "" : tab == Tab.BANQUE ? Lang.t("Choisis une conversion.") : Lang.t("Choisis un article."),
                tab == Tab.CARTES ? Lang.t("Les cartes achetées rejoignent ta collection, puis la Table du croupier.")
                    : tab == Tab.ROULEAU ? Lang.t("Les rouleaux achetés se placent dans ta machine, à la Table du croupier.")
                    : tab == Tab.COSMETIQUES ? Lang.t("Les cosmétiques habillent ton jeu sans rien changer aux combats. "
                        + "Certains se débloquent par les succès ou le bestiaire, les autres s'achètent.")
                    : "");
            buyButton.setDisabled(true);
            return;
        }
        showDetail(offer.price() == 0 ? offer.name()
            : Lang.f("{0}  -  {1}", offer.name(), Money.formatPrice(offer.price())), offer.text());
        buyButton.setDisabled(offer.blocked().get() != null);
    }

    private void showDetail(String heading, String text) {
        detailTitle.setText(heading);
        detailTitle.setColor(Color.WHITE);
        detailText.setText(text);
        detailText.setColor(Color.WHITE);
        layout();
    }

    /** Paie l'article choisi, ou dit pourquoi ce n'est pas possible. */
    private void onBuy() {
        if (leaving) return;
        if (selectedCosmetic != null) {
            onCosmetic(selectedCosmetic);
            return;
        }
        if (selected == null) return;
        if (selected == prestigeOffer && !prestigeArmed) { // le Croupier prévient d'abord : rangs et pièces repartent à 0
            confirmPrestige();
            return;
        }
        boolean ascending = selected == prestigeOffer;
        String blocked = selected.blocked().get();
        if (blocked == null && !profile.canAfford(selected.price())) {
            blocked = Lang.f("Il te manque {0}.", Money.formatPrice(profile.missing(selected.price())));
        }
        if (blocked != null || !selected.purchase().getAsBoolean()) {
            refuseSound.play();
            detailText.setText(blocked != null ? blocked : Lang.t("Achat impossible."));
            detailText.setColor(REFUSED);
            return;
        }
        purchaseSound.play();
        String name = selected.name();
        float scroll = this.scroll.getScrollY();
        showTab(tab); // met à jour les états (possédé, rang suivant…)
        this.scroll.layout();
        this.scroll.setScrollY(scroll);
        if (tab == Tab.BANQUE) {
            showDetail(Lang.t("Conversion faite !"), Lang.f("Tu as maintenant {0}.", profile.formatWealth()));
        } else if (ascending) {
            showDetail(Lang.f("{0} !", name), Lang.t("Tu repars sans rang et sans pièces. Ton Prestige vaut dans tous les combats, pour toujours."));
        } else showDetail(Lang.f("{0} : acheté !", name), tab == Tab.RANG ? Lang.t("Ton nouveau rang vaut dans tous les combats.")
            : tab == Tab.CARTES ? Lang.t("La carte t'attend à la Table du croupier.")
            : Lang.t("Place-le dans ta machine, à la Table du croupier."));
        detailTitle.setColor(Palette.GOLD);
        coin.clearActions();
        coin.addAction(Actions.sequence(Actions.scaleTo(1.2f, 1.2f, 0.08f), Actions.scaleTo(1f, 1f, 0.15f)));
    }

    /**
     * Avant le Prestige, le Croupier prévient (Astra, 2026-11-15) : les rangs et les pièces repartent à 0, sinon le
     * joueur rachèterait tout de suite ses rangs avec ce qu'il a gardé.
     */
    private void confirmPrestige() {
        GuideOverlay.Step warning = GuideOverlay.Step.say(Lang.f("Attention : passer au Prestige remet tes pièces et tes Lingots à 0 "
            + "(tu as {0}) et te fait rendre tous tes rangs. Tu gardes tes cartes, tes rouleaux, tes decks et ta "
            + "progression.", profile.formatWealth())).buttons(
            buttons.create(Lang.t("Passer au Prestige"), clickSound, () -> {
                warningGuide.stop();
                prestigeArmed = true;
                onBuy();
            }),
            buttons.create(Lang.t("Annuler"), clickSound, warningGuide::stop));
        warningGuide.toFront();
        warningGuide.play(List.of(warning), null);
    }

    private void refreshCoins() {
        coins.setText(profile.formatWealth());
        coins.pack();
        refreshTabDots();
    }

    /** Pastille des onglets Rang, Cartes et Rouleau : allumée s'il y a au moins un article achetable maintenant. */
    private void refreshTabDots() {
        for (Tab each : Tab.values()) {
            boolean any = switch (each) {
                case RANG    -> canBuyNextRank();
                case CARTES  -> canBuyACard();
                case ROULEAU -> canBuyAReel();
                default      -> false;
            };
            tabDots.get(each.ordinal()).setVisible(any);
        }
    }

    private boolean canBuyNextRank() {
        Rank next = profile.getNextRank();
        return next != null && profile.canAfford(next.getPrice(profile.getPrestige()));
    }

    private boolean canBuyACard() {
        for (Card card : cards) {
            String id = card.getId();
            EnemyKind king = kingCards.get(id);
            if (king != null && !profile.isKingCardOpen(king)) continue;
            if (!profile.isHardGateOpen(hardGates.get(id))) continue;
            if (profile.getOwnedCopies(id) < PlayerProfile.MAX_COPIES && profile.canAfford(cardPrices.get(id))) return true;
        }
        return false;
    }

    private boolean canBuyAReel() {
        for (Map.Entry<Symbol, Long> entry : ReelShop.getPrices().entrySet()) {
            Symbol symbol = entry.getKey();
            if (profile.ownsReel(symbol) || !profile.isHardGateOpen(ReelShop.getHardGate(symbol))) continue;
            if (profile.canAfford(entry.getValue())) return true;
        }
        return false;
    }

    /** Article achetable avec ce qu'on a : prix en vert et pastille en haut à droite de l'image. */
    private void markAffordable(Group cell) {
        Actor price = cell.getChildren().get(1); // la ligne du prix (voir cell)
        price.setColor(AFFORDABLE);
        price.setUserObject(AFFORDABLE);
        Actor holder = cell.getChildren().first();
        Image dot = new Image(dotTexture);
        dot.setSize(DOT_SIZE, DOT_SIZE);
        dot.setTouchable(Touchable.disabled);
        dot.setPosition(holder.getX() + holder.getWidth() - DOT_SIZE * 0.6f, holder.getY() + holder.getHeight() - DOT_SIZE * 0.6f);
        cell.addActor(dot);
    }

    /** @return une pastille ronde verte cerclée de sombre, pour {@link #markAffordable} et les onglets. */
    private static Texture newDotTexture() {
        Pixmap pixmap = new Pixmap(18, 18, Pixmap.Format.RGBA8888);
        pixmap.setColor(0.08f, 0.05f, 0.02f, 1f);
        pixmap.fillCircle(9, 9, 8);
        pixmap.setColor(AFFORDABLE);
        pixmap.fillCircle(9, 9, 6);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }


    // -------------------------------------------------------------------------
    // Mise en page et cycle de vie
    // -------------------------------------------------------------------------

    private float gridWidth() {
        return stage.getViewport().getWorldWidth() - MARGIN * 2 - PANEL_PAD * 2;
    }

    @Override
    protected void layoutContent(float width, float height) {
        title.setPosition(MARGIN, height - TITLE_TOP - title.getHeight() / 2f);

        coins.pack();
        coins.setPosition(width - MARGIN - coins.getWidth(), height - TITLE_TOP - coins.getHeight() / 2f);
        coin.setOrigin(Align.center);
        coin.setPosition(coins.getX() - 14f - COIN_SIZE, height - TITLE_TOP - COIN_SIZE / 2f);

        float tabsWidth = 0f;
        for (TextButton button : tabButtons) tabsWidth += button.getWidth() + 20f;
        float x = (width - tabsWidth + 20f) / 2f;
        for (int i = 0; i < tabButtons.size(); i++) {
            TextButton button = tabButtons.get(i);
            button.setPosition(x, height - TABS_TOP - button.getHeight() / 2f);
            tabDots.get(i).setPosition(button.getX() + button.getWidth() - DOT_SIZE * 0.7f,
                button.getY() + button.getHeight() - DOT_SIZE * 0.7f);
            x += button.getWidth() + 20f;
        }

        sortButton.setPosition(width - MARGIN - sortButton.getWidth(), height - TABS_TOP - sortButton.getHeight() / 2f);

        float panelTop = height - PANEL_TOP, panelBottom = BOTTOM_SPACE;
        panel.setBounds(MARGIN, panelBottom, width - MARGIN * 2, panelTop - panelBottom);
        scroll.setBounds(MARGIN + PANEL_PAD, panelBottom + PANEL_PAD, gridWidth(), panelTop - panelBottom - PANEL_PAD * 2);
        scroll.layout();

        float buttonY = (BOTTOM_SPACE - CasinoButtons.HEIGHT) / 2f;
        backButton.setPosition(MARGIN, buttonY);
        tutorialButton.setPosition(backButton.getX() + backButton.getWidth() + 20f, buttonY);
        buyButton.setPosition(width - MARGIN - buyButton.getWidth(), buttonY);
        float detailX = tutorialButton.getX() + tutorialButton.getWidth() + 40f;
        float detailWidth = buyButton.getX() - 40f - detailX;
        detailTitle.pack();
        detailTitle.setPosition(detailX, BOTTOM_SPACE - 18f - detailTitle.getHeight());
        detailText.setWidth(detailWidth);
        detailText.setHeight(detailText.getPrefHeight());
        detailText.setPosition(detailX, detailTitle.getY() - 6f - detailText.getHeight());
    }

    /** Échap referme la fiche d'un article, sinon revient au menu principal. */
    @Override
    protected boolean onKey(int keycode) {
        if (keycode != Input.Keys.ESCAPE) return false;
        clickSound.play();
        if (detail.isShown()) detail.hide();
        else onBack();
        return true;
    }

    @Override
    public void show() {
        super.show();
        stage.setScrollFocus(scroll);
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        if (tab != Tab.RANG) showTab(tab); // la grille suit la largeur
        layout();
        detail.layout();
    }


    @Override
    public void dispose() {
        super.dispose();
        firstVisit.dispose();
        croupierPortrait.dispose();
        dotTexture.dispose();
        reelTextures.values().forEach(Texture::dispose);
        purchaseSound.dispose();
        refuseSound.dispose();
        detail.dispose();
        cosmeticPreview.dispose();
        Fonts.release(coinsFont);
        Fonts.release(headFont);
        Fonts.release(bodyFont);
        Fonts.release(smallFont);
    }
}
