package fr.astratime.lucky.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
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
import fr.astratime.lucky.assets.Fonts;
import fr.astratime.lucky.assets.Palette;
import fr.astratime.lucky.assets.VolumeSound;
import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.Combo;
import fr.astratime.lucky.entities.RankBonus;
import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.loaders.CardLoader;
import fr.astratime.lucky.progress.DeckDraft;
import fr.astratime.lucky.progress.MachineDraft;
import fr.astratime.lucky.progress.ReelShop;
import fr.astratime.lucky.progress.PlayerProfile;
import fr.astratime.lucky.progress.Money;
import fr.astratime.lucky.progress.Rank;
import fr.astratime.lucky.progress.TableSort;
import fr.astratime.lucky.assets.EnemyTextures;
import fr.astratime.lucky.views.GuideOverlay;
import fr.astratime.lucky.views.SidePanel;
import fr.astratime.lucky.views.Tooltip;
import fr.astratime.lucky.views.UpgradeOverlay;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Table du croupier : le joueur y prépare ce qu'il emmène au combat, en quatre onglets.
 * <ul>
 *   <li>« Deck » : les {@link PlayerProfile#DECK_SIZE} cartes de son deck, parmi
 *       celles qu'il possède (collection de départ, coffres, boutique) ;</li>
 *   <li>« Rouleaux » : les {@link Symbol#MACHINE_SIZE} rouleaux de sa machine,
 *       tous différents, parmi les classiques et ceux achetés à la boutique ;</li>
 *   <li>« Rang » : le {@link Rank rang} avec lequel il joue, parmi ceux achetés
 *       à la boutique (ou sans rang), par exemple pour jouer moins fort ;</li>
 *   <li>« Prestige » : le niveau de Prestige avec lequel il joue, parmi ceux atteints
 *       (ou sans Prestige), pour les mêmes raisons (Astra, 2026-11-26).</li>
 * </ul>
 *
 * À gauche, sa collection : chaque carte, avec le nombre d'exemplaires déjà
 * dans le deck sur le nombre qu'il peut y mettre ({@link PlayerProfile#DECK_MAX_COPIES} s'il la possède,
 * et pas avec sa version « + »). Clic gauche : un exemplaire de plus ; clic
 * droit : un de moins. À droite, le deck : le compteur de cartes et la liste,
 * où un clic retire un exemplaire. « Enregistrer » n'est possible qu'avec
 * exactement {@link PlayerProfile#DECK_SIZE} cartes ; « Retour » abandonne les changements.
 * Dans l'onglet « Rouleaux », un clic place un rouleau dans la machine ou l'en
 * retire. Dans l'onglet « Rang », un clic choisit un rang acheté, dans l'onglet « Prestige »
 * un niveau atteint. « Enregistrer » enregistre le deck et la machine, complets tous
 * les deux, le rang et le Prestige choisis.
 *
 * Le bouton « Tri » (en haut de la collection) change l'ordre des cartes ou
 * des rouleaux (voir {@link TableSort}) ; par défaut, le deck et la machine du
 * joueur s'affichent en premier. L'ordre se refait au changement de tri,
 * d'onglet ou de deck, pas à chaque clic, pour qu'une carte ne saute pas sous la souris.
 *
 * Une carte possédée en {@link Card#UPGRADE_COST} exemplaires montre le bouton
 * « FUSIONNER » : ils deviennent un exemplaire de sa version « + » (voir
 * {@link PlayerProfile#upgradeCard(String)}), tout de suite enregistré.
 */
public class CroupierTableScreen extends CasinoMenuScreen {

    private static final String DEAL_SOUND   = "sounds/card-deal.ogg";
    private static final String REFUSE_SOUND = "sounds/coins/loss.ogg";
    private static final String UPGRADE_SOUND = "sounds/shop/card_upgrade.ogg";

    private static final float TITLE_TOP    = 100f;
    private static final float PANEL_TOP    = 190f;
    private static final float BOTTOM_SPACE = 130f;
    private static final float PANEL_PAD    = 30f;
    private static final float SLOT_WIDTH   = 126f;
    private static final float DECK_WIDTH   = 470f;
    /** Hauteur d'une ligne de la liste du deck (26 depuis le bouton « Fiche » : 20 lignes et le bouton tiennent). */
    private static final float DECK_ROW     = 26f;
    private static final float CARD_WIDTH   = 110f;
    private static final float CARD_HEIGHT  = 154f;   // images 480 x 672
    private static final float REEL_WIDTH   = 144f;
    private static final float REEL_HEIGHT  = 120f;
    /** Épaisseur du cadre doré d'un rouleau dans la machine. */
    private static final float REEL_FRAME   = 5f;
    private static final float CELL_GAP     = 16f;
    /** Hauteur que peut prendre le nom d'un rouleau sous son image (sur deux lignes au besoin). */
    private static final float REEL_NAME_MAX_HEIGHT = 44f;
    /** En dessous de cette réduction sur une ligne, un nom long passe sur deux lignes. */
    private static final float TWO_LINES_BELOW = 0.8f;
    private static final float HOVER_SCALE  = 1.06f;
    private static final Color REFUSED      = new Color(1f, 0.45f, 0.45f, 1f);
    private static final Color USED_UP      = new Color(0.6f, 0.6f, 0.6f, 1f);
    /** Emplacement de deck qu'on ne modifie pas : bien plus sombre que celui qu'on modifie. */
    private static final Color OTHER_SLOT   = new Color(0.35f, 0.35f, 0.35f, 1f);
    /** Rang acheté mais pas choisi. */
    private static final Color OWNED_RANK   = new Color(0.75f, 0.75f, 0.75f, 1f);

    private final PlayerProfile   profile;
    private final DeckDraft       draft;
    private final MachineDraft    machineDraft;
    /** Première visite : le Croupier présente l'écran. */
    private final FirstVisitGuide firstVisit;
    /** Le Croupier prévient avant de quitter la table avec des changements non enregistrés (2026-12-02). */
    private final Texture         croupierPortrait = EnemyTextures.newCroupierPortrait();
    private final GuideOverlay    leaveGuide;
    private final CardTextures    cardTextures = assets.cardTextures();
    private final Tooltip         tooltip = new Tooltip(hud);
    private final Sound           dealSound;
    private final Sound           refuseSound;
    private final Sound           upgradeSound;
    /** Fenêtre de fusion d'une carte en sa version « + ». */
    private final UpgradeOverlay  upgradeOverlay;
    private final Function<String, Card> factory = CardLoader.cardFactory();
    private final BitmapFont      headFont    = Fonts.jersey(44, Palette.GOLD, 3f, Palette.TEXT_SHADE);
    private final BitmapFont      counterFont = Fonts.jersey(64, Color.WHITE, 4f, Palette.TEXT_SHADE);
    private final BitmapFont      countFont   = Fonts.jersey(28, Color.WHITE, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      rowFont     = Fonts.jersey(30, Color.WHITE, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      hintFont    = Fonts.jersey(26, Palette.CREAM, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      upgradeFont = Fonts.jersey(22, Color.WHITE, 2f, Palette.TEXT_SHADE);

    /** Une carte de chaque sorte possédée, par id, dans l'ordre de la collection. */
    private final Map<String, Card> cards = new LinkedHashMap<>();

    private final Image       collectionPanel;
    private final Image       deckPanel;
    private final Label       collectionHead;
    private final Label       deckHead;
    private final Label       counter;
    private final Table       grid = new Table();
    private final ScrollPane  scroll;
    private final List<Group> cells = new ArrayList<>();
    /** Case de chaque carte de la collection, par id. */
    private final Map<String, Group> cellsById = new LinkedHashMap<>();
    private final Map<String, Label> cellCounts = new LinkedHashMap<>();
    /** Bouton « FUSIONNER » de chaque carte de la collection, par id. */
    private final Map<String, Group> cellUpgrades = new LinkedHashMap<>();
    private final Table       deckList = new Table();
    /** Fiche du deck (2026-11-20) : familles, archétypes et combinaisons possibles, à la place de la liste. */
    private final Table       deckSheet = new Table();
    private final TextButton  sheetButton;
    private boolean           sheetShown;
    /** Images des rouleaux possédés. */
    private final Map<Symbol, Texture> reelTextures = new EnumMap<>(Symbol.class);
    private final Table       reelGrid = new Table();
    private final ScrollPane  reelScroll;
    private final List<Group> reelCells = new ArrayList<>();
    /** Case de chaque rouleau possédé. */
    private final Map<Symbol, Group> reelCellsBySymbol = new EnumMap<>(Symbol.class);
    /** Rouleaux possédés, dans l'ordre affiché (celui de {@link #reelCells}). */
    private final List<Symbol> reelOrder = new ArrayList<>();
    private final Map<Symbol, Label> reelStates = new EnumMap<>(Symbol.class);
    /** Cadre doré derrière chaque rouleau, visible quand il est dans la machine. */
    private final Map<Symbol, Image> reelFrames = new EnumMap<>(Symbol.class);
    private final Table       machineList = new Table();
    private final TextButton  deckTab;
    private final TextButton  reelsTab;
    private final TextButton  rankTab;
    private final TextButton  prestigeTab;
    /** Onglet « Rang » : une ligne par rang (et « Sans rang »), dans le panneau de gauche. */
    private final Table       rankList = new Table();
    private final ScrollPane  rankScroll;
    /** Lignes de l'onglet « Rang », par rang ({@code null} : sans rang). */
    private final Map<Rank, Table> rankRows = new LinkedHashMap<>();
    private final Map<Rank, Label> rankStates = new LinkedHashMap<>();
    /** Panneau de droite de l'onglet « Rang » : le rang choisi et ses bonus. */
    private final Table       rankDetail = new Table();
    private final Label       rankName;
    private final Label       rankText;
    /** Rang choisi, enregistré par « Enregistrer » ({@code null} : sans rang). */
    private Rank              chosenRank;
    /** Onglet « Prestige » : une ligne par niveau (0 : sans Prestige), et le panneau du niveau choisi. */
    private final Table       prestigeList = new Table();
    private final ScrollPane  prestigeScroll;
    private final List<Table> prestigeRows = new ArrayList<>();
    private final List<Label> prestigeStates = new ArrayList<>();
    private final Table       prestigeDetail = new Table();
    private final Label       prestigeName;
    private final Label       prestigeText;
    private int               chosenPrestige;
    private final TextButton  classicButton;
    /** Change l'ordre des cartes (onglet « Deck ») ou des rouleaux (onglet « Rouleaux »). */
    private final TextButton  sortButton;
    private TableSort.CardSort cardSort = TableSort.CardSort.DECK_FIRST;
    /** Filtre de la collection (2026-12-02) : une enseigne, les archétypes, les autres, les nouvelles. */
    private final TextButton  filterButton;
    private TableSort.CardFilter cardFilter = TableSort.CardFilter.ALL;
    private TableSort.ReelSort reelSort = TableSort.ReelSort.MACHINE_FIRST;
    private final Label       hint;
    private final TextButton  saveButton;
    private final TextButton  starterButton;
    private final TextButton  clearButton;
    private final TextButton  backButton;
    /** Rejoue la présentation du Croupier. */
    private final TextButton  tutorialButton;

    private int     columns = 6;
    private int     reelColumns = 4;
    /** Onglets de la table. */
    private enum Tab { DECK, REELS, RANK, PRESTIGE }
    /** Onglet affiché. */
    private Tab     tab = Tab.DECK;
    /** Emplacements de deck (« Deck 1 » à « Deck 3 ») ; celui qu'on modifie, enregistré par « Enregistrer ». */
    private final List<TextButton> slotButtons = new ArrayList<>();
    private int editingSlot;

    public CroupierTableScreen(LuckyGame luckyGame) {
        super(luckyGame, Lang.t("TABLE DU CROUPIER"), 84, 0.65f);
        this.profile   = luckyGame.getProfile();
        this.draft     = new DeckDraft(profile);
        this.machineDraft = new MachineDraft(profile);
        dealSound   = new VolumeSound(Gdx.audio.newSound(Gdx.files.internal(DEAL_SOUND)), assets.audio);
        refuseSound = new VolumeSound(Gdx.audio.newSound(Gdx.files.internal(REFUSE_SOUND)), assets.audio);
        upgradeSound = new VolumeSound(Gdx.audio.newSound(Gdx.files.internal(UPGRADE_SOUND)), assets.audio);
        TextureRegionDrawable pixel = new TextureRegionDrawable(new TextureRegion(hud.pixel));
        collectionPanel = new Image(hud.panelDrawable());
        deckPanel       = new Image(hud.panelDrawable());
        collectionPanel.setTouchable(Touchable.disabled);
        deckPanel.setTouchable(Touchable.disabled);
        collectionHead = new Label(Lang.t("MA COLLECTION"), new Label.LabelStyle(headFont, Color.WHITE));
        deckHead       = new Label(Lang.t("MON DECK"), new Label.LabelStyle(headFont, Color.WHITE));
        counter        = new Label("", new Label.LabelStyle(counterFont, Color.WHITE));
        hint = new Label(Lang.t("Clic gauche : ajouter. Clic droit : retirer."), new Label.LabelStyle(hintFont, Color.WHITE));

        buildCollection();
        scroll = new ScrollPane(grid);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);

        for (Symbol symbol : profile.getOwnedReels()) {
            reelTextures.put(symbol, new Texture(Gdx.files.internal(symbol.getAssetPath())));
            reelCellsBySymbol.put(symbol, buildReelCell(symbol));
        }
        sortReels();
        reelScroll = new ScrollPane(reelGrid);
        reelScroll.setScrollingDisabled(true, false);
        reelScroll.setFadeScrollBars(false);
        reelScroll.setOverscroll(false, false);

        chosenRank = profile.getActiveRank();
        rankName = new Label("", new Label.LabelStyle(headFont, Color.WHITE));
        rankText = new Label("", new Label.LabelStyle(rowFont, Color.WHITE));
        rankText.setWrap(true);
        buildRankList();
        rankScroll = new ScrollPane(rankList);
        rankScroll.setScrollingDisabled(true, false);
        rankScroll.setFadeScrollBars(false);
        rankScroll.setOverscroll(false, false);
        rankDetail.top().left();
        rankDetail.add(rankName).left().width(DECK_WIDTH - PANEL_PAD * 2).padBottom(12f).row();
        rankDetail.add(rankText).left().width(DECK_WIDTH - PANEL_PAD * 2).row();

        chosenPrestige = profile.getActivePrestige();
        prestigeName = new Label("", new Label.LabelStyle(headFont, Color.WHITE));
        prestigeText = new Label("", new Label.LabelStyle(rowFont, Color.WHITE));
        prestigeText.setWrap(true);
        buildPrestigeList();
        prestigeScroll = new ScrollPane(prestigeList);
        prestigeScroll.setScrollingDisabled(true, false);
        prestigeScroll.setFadeScrollBars(false);
        prestigeScroll.setOverscroll(false, false);
        prestigeDetail.top().left();
        prestigeDetail.add(prestigeName).left().width(DECK_WIDTH - PANEL_PAD * 2).padBottom(12f).row();
        prestigeDetail.add(prestigeText).left().width(DECK_WIDTH - PANEL_PAD * 2).row();

        deckTab  = buttons.create(Lang.t("Deck"), clickSound, () -> showTab(Tab.DECK));
        reelsTab = buttons.create(Lang.t("Rouleaux"), clickSound, () -> showTab(Tab.REELS));
        rankTab  = buttons.create(Lang.t("Rang"), clickSound, () -> showTab(Tab.RANK));
        prestigeTab = buttons.create(Lang.t("Prestige"), clickSound, () -> showTab(Tab.PRESTIGE));
        saveButton    = buttons.createAction(Lang.t("Enregistrer"), clickSound, this::onSave);
        starterButton = buttons.create(Lang.t("Deck de départ"), clickSound, () -> {
            draft.resetToStarter();
            sortCollection();
            refresh();
        });
        classicButton = buttons.create(Lang.t("Rouleaux de départ"), clickSound, () -> {
            machineDraft.resetToClassic();
            sortReels();
            refresh();
        });
        clearButton   = buttons.create(Lang.t("Vider"), clickSound, () -> {
            if (tab == Tab.REELS) machineDraft.clear(); else draft.clear();
            refresh();
        });
        sortButton    = buttons.create(sortText(), clickSound, this::nextSort);
        filterButton  = buttons.create(filterText(), clickSound, this::nextFilter);
        sheetButton   = buttons.create(Lang.t("Fiche"), clickSound, this::toggleSheet);
        backButton    = buttons.create(Lang.t("Retour"), clickSound, this::onBack);
        editingSlot = profile.getDeckSlot();
        for (int i = 0; i < PlayerProfile.DECK_SLOTS; i++) {
            int slot = i;
            TextButton button = buttons.create(Lang.f("Deck {0}", i + 1), clickSound, () -> selectSlot(slot));
            button.setWidth(SLOT_WIDTH);
            slotButtons.add(button);
        }
        tutorialButton = buttons.create(Lang.t("Tutoriel"), clickSound, this::replayGuide);

        upgradeOverlay = new UpgradeOverlay(hud, buttons, clickSound, upgradeSound);
        stage.addActor(collectionPanel);
        stage.addActor(deckPanel);
        stage.addActor(collectionHead);
        stage.addActor(deckHead);
        stage.addActor(counter);
        stage.addActor(scroll);
        stage.addActor(deckList);
        stage.addActor(deckSheet);
        stage.addActor(sheetButton);
        stage.addActor(reelScroll);
        stage.addActor(machineList);
        stage.addActor(rankScroll);
        stage.addActor(rankDetail);
        stage.addActor(prestigeScroll);
        stage.addActor(prestigeDetail);
        stage.addActor(deckTab);
        stage.addActor(reelsTab);
        stage.addActor(rankTab);
        stage.addActor(prestigeTab);
        stage.addActor(classicButton);
        stage.addActor(sortButton);
        stage.addActor(filterButton);
        stage.addActor(hint);
        stage.addActor(saveButton);
        stage.addActor(starterButton);
        stage.addActor(clearButton);
        stage.addActor(backButton);
        stage.addActor(tutorialButton);
        slotButtons.forEach(stage::addActor);
        stage.addActor(tooltip.getActor());
        stage.addActor(upgradeOverlay.getActor());
        reveal();

        layout();
        showTab(Tab.DECK);
        firstVisit = new FirstVisitGuide(stage, hud, clickSound, profile, PlayerProfile.GUIDE_TABLE, this::guideSteps);
        leaveGuide = new GuideOverlay(hud, croupierPortrait);
        stage.addActor(leaveGuide);
        fade.toFront();
    }

    /**
     * Le Croupier présente la table, puis fait manipuler le joueur : retirer
     * une carte du deck et en ajouter une, puis la même chose avec un rouleau.
     */
    private List<GuideOverlay.Step> guideSteps() {
        int[] before = new int[1];
        List<GuideOverlay.Step> steps = new ArrayList<>();
        steps.add(GuideOverlay.Step.say(Lang.t("La Table du croupier. Ici, tu prépares ce que tu emmènes au combat."))
            .onStart(() -> showTab(Tab.DECK)));
        steps.add(GuideOverlay.Step.say(Lang.t("À gauche, ta collection : toutes les cartes que tu possèdes."),
            () -> GuideOverlay.boundsOf(collectionPanel)));
        steps.add(GuideOverlay.Step.say(Lang.f("À droite, ton deck. Il fait {0} cartes, chacune une seule fois. Tu le joues dans "
            + "tous les modes.",
            PlayerProfile.DECK_SIZE),
            () -> GuideOverlay.boundsOf(deckPanel)));
        steps.add(GuideOverlay.Step.action(Lang.t("Retire une carte : clique sur une ligne de ton deck."),
                () -> GuideOverlay.boundsOf(deckPanel), () -> draft.size() < before[0])
            .onStart(() -> before[0] = draft.size()));
        steps.add(GuideOverlay.Step.action(Lang.t("Ajoute une carte : clic gauche sur une carte de ta collection. Clic droit l'enlève du deck."),
                () -> GuideOverlay.boundsOf(collectionPanel), () -> draft.size() > before[0])
            .onStart(() -> before[0] = draft.size()));
        steps.add(GuideOverlay.Step.say(Lang.f("Quand tu as {0} exemplaires d'une carte, FUSIONNER apparaît dessus. Pour {1} "
            + "pièces, ils deviennent une carte +, avec un liseré doré et des valeurs +50 %.", Card.UPGRADE_COST,
            Money.formatCoins(Card.UPGRADE_PRICE)),
            () -> GuideOverlay.boundsOf(collectionPanel)));
        if (!profile.isAdmin()) { // le mode ADMIN a un seul deck
            steps.add(GuideOverlay.Step.say(Lang.f("Tu peux garder {0} decks, et choisir lequel jouer. Fiche : tout ton deck "
                + "d'un coup d'oeil.", PlayerProfile.DECK_SLOTS), this::deckButtonsBounds));
        }
        steps.add(GuideOverlay.Step.action(Lang.t("Ta machine a ses propres rouleaux. Ouvre l'onglet Rouleaux."),
            () -> GuideOverlay.boundsOf(reelsTab), () -> tab == Tab.REELS));
        steps.add(GuideOverlay.Step.say(Lang.f("Tes rouleaux. Ceux encadrés d'or tournent dans ta machine. Elle en prend {0}, tous différents.",
            Symbol.MACHINE_SIZE), () -> GuideOverlay.boundsOf(collectionPanel)));
        steps.add(GuideOverlay.Step.action(Lang.t("Retire un rouleau : clique sur un rouleau encadré d'or, ou sur une ligne de ta machine."),
                () -> GuideOverlay.boundsOf(collectionPanel).merge(GuideOverlay.boundsOf(deckPanel)),
                () -> machineDraft.size() < before[0])
            .onStart(() -> before[0] = machineDraft.size()));
        steps.add(GuideOverlay.Step.action(Lang.t("Place un rouleau : clique sur un rouleau sans cadre doré."),
                () -> GuideOverlay.boundsOf(collectionPanel), () -> machineDraft.size() > before[0])
            .onStart(() -> before[0] = machineDraft.size()));
        steps.add(GuideOverlay.Step.say(Lang.t("L'onglet Rang te laisse choisir avec quel rang tu joues, parmi ceux que tu as achetés."),
            () -> GuideOverlay.boundsOf(rankTab)));
        steps.add(GuideOverlay.Step.say(Lang.t("L'onglet Prestige fait pareil avec les niveaux de Prestige que tu as atteints."),
            () -> GuideOverlay.boundsOf(prestigeTab)));
        steps.add(GuideOverlay.Step.say(Lang.t("Enregistre pour garder ton deck, ta machine, ton rang et ton Prestige. Retour les laisse comme avant."),
            () -> GuideOverlay.boundsOf(saveButton).merge(GuideOverlay.boundsOf(backButton))));
        return steps;
    }

    /** Les boutons des decks enregistrés et celui de la fiche du deck. */
    private Rectangle deckButtonsBounds() {
        Rectangle bounds = GuideOverlay.boundsOf(sheetButton);
        for (TextButton button : slotButtons) bounds.merge(GuideOverlay.boundsOf(button));
        return bounds;
    }

    /** Bouton « Tutoriel » : le Croupier présente la table de nouveau. */
    private void replayGuide() {
        firstVisit.replay();
        fade.toFront();
    }

    /** Affiche l'onglet {@code shown}. */
    private void showTab(Tab shown) {
        tab = shown;
        boolean deck = shown == Tab.DECK, reels = shown == Tab.REELS, ranks = shown == Tab.RANK;
        boolean prestige = shown == Tab.PRESTIGE, rank = ranks || prestige; // onglets sans tri ni compteur
        deckTab.setColor(deck ? Color.WHITE : USED_UP);
        reelsTab.setColor(reels ? Color.WHITE : USED_UP);
        rankTab.setColor(ranks ? Color.WHITE : USED_UP);
        prestigeTab.setColor(prestige ? Color.WHITE : USED_UP);
        scroll.setVisible(deck);
        deckList.setVisible(deck && !sheetShown);
        deckSheet.setVisible(deck && sheetShown);
        sheetButton.setVisible(deck);
        starterButton.setVisible(deck);
        for (TextButton button : slotButtons) button.setVisible(deck && !profile.isAdmin()); // le mode ADMIN a un seul deck
        reelScroll.setVisible(reels);
        machineList.setVisible(reels);
        classicButton.setVisible(reels);
        clearButton.setVisible(!rank);
        sortButton.setVisible(!rank);
        filterButton.setVisible(deck);
        counter.setVisible(!rank);
        rankScroll.setVisible(ranks);
        rankDetail.setVisible(ranks);
        prestigeScroll.setVisible(prestige);
        prestigeDetail.setVisible(prestige);
        collectionHead.setText(switch (shown) {
            case DECK  -> Lang.t("MA COLLECTION");
            case REELS -> Lang.t("MES ROULEAUX");
            case RANK  -> Lang.t("MES RANGS");
            case PRESTIGE -> Lang.t("MES PRESTIGES");
        });
        deckHead.setText(switch (shown) {
            case DECK  -> Lang.t("MON DECK");
            case REELS -> Lang.t("MA MACHINE");
            case RANK  -> Lang.t("MON RANG");
            case PRESTIGE -> Lang.t("MON PRESTIGE");
        });
        stage.setScrollFocus(scrollOf(shown));
        if (deck) sortCollection();
        if (reels) sortReels();
        buttons.setText(sortButton, sortText());
        refresh();
    }

    // -------------------------------------------------------------------------
    // Tri
    // -------------------------------------------------------------------------

    /** @return le texte du bouton « Tri » pour l'onglet affiché. */
    private String sortText() {
        String label = tab == Tab.REELS ? reelSort.getLabel() : cardSort.getLabel();
        return Lang.f("Tri : {0}", label);
    }

    /** Bouton « Tri » : passe au tri suivant de l'onglet affiché. */
    private void nextSort() {
        if (tab == Tab.REELS) {
            reelSort = reelSort.next();
            sortReels();
        } else {
            cardSort = cardSort.next();
            sortCollection();
        }
        buttons.setText(sortButton, sortText());
        refresh();
    }

    /** @return le texte du bouton « Filtre ». */
    private String filterText() {
        return Lang.f("Filtre : {0}", cardFilter.getLabel());
    }

    /** Bouton « Filtre » : passe au filtre suivant (Tout, une enseigne, Archétypes, Autres, Nouvelles). */
    private void nextFilter() {
        cardFilter = cardFilter.next();
        buttons.setText(filterButton, filterText());
        sortCollection();
        layout();
        refresh();
    }

    /** Range les cases de la collection dans l'ordre du tri choisi (celles du filtre seulement), et remonte la liste. */
    private void sortCollection() {
        List<Card> sorted = TableSort.sortCards(new ArrayList<>(cards.values()), draft.getCopies(), cardSort);
        cards.clear();
        cells.clear();
        for (Card card : sorted) {
            cards.put(card.getId(), card);
            if (cardFilter.matches(card, profile.isNewCard(card.getId()))) cells.add(cellsById.get(card.getId()));
        }
        grid.clearChildren(); // la grille se refait à la mise en page
        if (scroll != null) scroll.setScrollY(0f);
    }

    /** Range les cases des rouleaux dans l'ordre du tri choisi, et remonte la liste. */
    private void sortReels() {
        reelOrder.clear();
        reelOrder.addAll(TableSort.sortReels(profile.getOwnedReels(), machineDraft.getReels(), reelSort));
        reelCells.clear();
        for (Symbol symbol : reelOrder) reelCells.add(reelCellsBySymbol.get(symbol));
        reelGrid.clearChildren();
        if (reelScroll != null) reelScroll.setScrollY(0f);
    }

    /** @return la liste qui défile dans l'onglet {@code shown}. */
    private ScrollPane scrollOf(Tab shown) {
        return switch (shown) {
            case DECK  -> scroll;
            case REELS -> reelScroll;
            case RANK  -> rankScroll;
            case PRESTIGE -> prestigeScroll;
        };
    }

    // -------------------------------------------------------------------------
    // Rang
    // -------------------------------------------------------------------------

    /**
     * Une ligne par rang, du plus bas au plus haut, après « Sans rang » : son nom,
     * sa présentation et ses bonus, et à droite « Joué », « Acquis » ou « À la boutique ».
     * Un clic sur un rang acheté le choisit.
     */
    private void buildRankList() {
        rankList.top().left();
        List<Rank> choices = new ArrayList<>();
        choices.add(null);
        choices.addAll(List.of(Rank.values()));
        for (Rank rank : choices) {
            Table row = new Table();
            row.setTouchable(Touchable.enabled);
            row.setBackground(hud.insetDrawable());
            row.pad(10f, 18f, 10f, 18f);
            Label name = new Label(rankTitle(rank), new Label.LabelStyle(rowFont, Palette.GOLD));
            Label text = new Label(rankBody(rank), new Label.LabelStyle(hintFont, Color.WHITE));
            text.setWrap(true);
            Label state = new Label("", new Label.LabelStyle(countFont, Color.WHITE));
            state.setAlignment(Align.right);
            Table left = new Table();
            left.add(name).left().row();
            left.add(text).growX().left();
            row.add(left).growX().left().padRight(16f);
            row.add(state).width(190f).right();
            boolean owned = rank == null || profile.ownsRank(rank);
            row.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1 && owned && rank != chosenRank) name.setColor(Color.WHITE);
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    super.exit(event, x, y, pointer, toActor);
                    if (pointer == -1) name.setColor(Palette.GOLD);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) { pickRank(rank, row); }
            });
            rankRows.put(rank, row);
            rankStates.put(rank, state);
            rankList.add(row).growX().padBottom(8f).row();
        }
    }

    /** @return le nom du rang, ou « Sans rang ». */
    private static String rankTitle(Rank rank) { return rank == null ? Lang.t("Sans rang") : rank.getTitle(); }

    /** @return la présentation du rang et ses bonus. */
    private static String rankBody(Rank rank) {
        return rank == null ? Lang.t("Aucun bonus de rang.") : rank.getDescription() + " " + rank.getBonusText();
    }

    /** Choisit le rang {@code rank} s'il est acheté, sinon dit qu'il s'achète à la boutique. */
    private void pickRank(Rank rank, Actor feedback) {
        if (rank != null && !profile.ownsRank(rank)) {
            refuse(Lang.t("Ce rang s'achète d'abord à la boutique"), feedback);
            return;
        }
        if (rank == chosenRank) return;
        chosenRank = rank;
        dealSound.play();
        refresh();
    }

    /** Met à jour les lignes des rangs (joué, acquis, à la boutique) et le panneau du rang choisi. */
    private void refreshRanks() {
        for (Map.Entry<Rank, Table> entry : rankRows.entrySet()) {
            Rank rank = entry.getKey();
            boolean owned = rank == null || profile.ownsRank(rank);
            Label state = rankStates.get(rank);
            state.setText(rank == chosenRank ? Lang.t("Joué") : owned ? Lang.t("Acquis") : Lang.t("À la boutique"));
            state.setColor(rank == chosenRank ? Palette.GOLD : Color.WHITE);
            entry.getValue().setColor(rank == chosenRank ? Color.WHITE : owned ? OWNED_RANK : OTHER_SLOT);
        }
        rankName.setText(rankTitle(chosenRank));
        String prestige = chosenPrestige == 0 ? "" : "\n\n" + prestigeBonusText(chosenPrestige);
        rankText.setText(rankBody(chosenRank) + prestige);
    }

    // -------------------------------------------------------------------------
    // Prestige
    // -------------------------------------------------------------------------

    /**
     * Une ligne par niveau, de « Sans Prestige » au Prestige X : son nom, ses bonus,
     * et à droite « Joué », « Atteint » ou « Pas encore atteint ». Un clic sur un niveau atteint le choisit.
     */
    private void buildPrestigeList() {
        prestigeList.top().left();
        for (int i = 0; i <= PlayerProfile.MAX_PRESTIGE; i++) {
            int level = i;
            Table row = new Table();
            row.setTouchable(Touchable.enabled);
            row.setBackground(hud.insetDrawable());
            row.pad(10f, 18f, 10f, 18f);
            Label name = new Label(prestigeTitle(level), new Label.LabelStyle(rowFont, Palette.GOLD));
            Label text = new Label(level == 0 ? Lang.t("Aucun bonus de Prestige.")
                : Lang.f("PV, attaque et défense {0}, gains +{1} % (rang compris).", PlayerProfile.prestigeFactorText(level),
                    level * RankBonus.PRESTIGE_PERCENT),
                new Label.LabelStyle(hintFont, Color.WHITE));
            text.setWrap(true);
            Label state = new Label("", new Label.LabelStyle(countFont, Color.WHITE));
            state.setAlignment(Align.right);
            state.setWrap(true);
            Table left = new Table();
            left.add(name).left().row();
            left.add(text).growX().left();
            row.add(left).growX().left().padRight(16f);
            row.add(state).width(190f).right();
            row.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1 && profile.ownsPrestige(level) && level != chosenPrestige) name.setColor(Color.WHITE);
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    super.exit(event, x, y, pointer, toActor);
                    if (pointer == -1) name.setColor(Palette.GOLD);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) { pickPrestige(level, row); }
            });
            prestigeRows.add(row);
            prestigeStates.add(state);
            prestigeList.add(row).growX().padBottom(8f).row();
        }
    }

    /** @return « Prestige IV », ou « Sans Prestige ». */
    private static String prestigeTitle(int level) {
        return level == 0 ? Lang.t("Sans Prestige") : Lang.f("Prestige {0}", PlayerProfile.prestigeNumeral(level));
    }

    /** @return les bonus du niveau {@code level} (au moins I), en une phrase. */
    private static String prestigeBonusText(int level) {
        return Lang.f("Prestige {0} : PV, attaque et défense {1}, gains +{2} % (rang compris).",
            PlayerProfile.prestigeNumeral(level), PlayerProfile.prestigeFactorText(level), level * RankBonus.PRESTIGE_PERCENT);
    }

    /** Choisit le niveau {@code level} s'il est atteint, sinon dit qu'il s'atteint à la boutique. */
    private void pickPrestige(int level, Actor feedback) {
        if (!profile.ownsPrestige(level)) {
            refuse(Lang.t("Ce Prestige s'atteint d'abord à la boutique"), feedback);
            return;
        }
        if (level == chosenPrestige) return;
        chosenPrestige = level;
        dealSound.play();
        refresh();
    }

    /** Met à jour les lignes des niveaux (joué, atteint, pas encore) et le panneau du niveau choisi. */
    private void refreshPrestige() {
        for (int level = 0; level < prestigeRows.size(); level++) {
            boolean owned = profile.ownsPrestige(level);
            Label state = prestigeStates.get(level);
            state.setText(level == chosenPrestige ? Lang.t("Joué") : owned ? Lang.t("Atteint") : Lang.t("Pas encore atteint"));
            state.setColor(level == chosenPrestige ? Palette.GOLD : Color.WHITE);
            prestigeRows.get(level).setColor(level == chosenPrestige ? Color.WHITE : owned ? OWNED_RANK : OTHER_SLOT);
        }
        prestigeName.setText(prestigeTitle(chosenPrestige));
        String body = chosenPrestige == 0 ? Lang.t("Aucun bonus de Prestige.") : prestigeBonusText(chosenPrestige)
            + "\n\n" + Lang.f("Tes PV max, ton attaque et ta défense ne descendent pas sous {0} % de ceux de la Légende du Jackpot.",
                Rank.PRESTIGE_FLOOR_PERCENT);
        body += "\n\n" + Lang.f("Prestige atteint : {0}. Les prix des rangs et les sceaux suivent celui-ci, pas celui joué.",
            profile.getPrestige() == 0 ? Lang.t("aucun") : PlayerProfile.prestigeNumeral(profile.getPrestige()));
        prestigeText.setText(body);
    }

    // -------------------------------------------------------------------------
    // Rouleaux
    // -------------------------------------------------------------------------

    /**
     * Case d'un rouleau possédé : son image et, dessous, son nom (cadre et nom en or s'il est
     * dans la machine). Un clic le place dans la machine ou l'en retire.
     */
    private Group buildReelCell(Symbol symbol) {
        Group cell = new Group();
        cell.setSize(REEL_WIDTH, REEL_HEIGHT + 34f);
        Group holder = new Group();
        holder.setSize(REEL_WIDTH, REEL_HEIGHT);
        holder.setPosition(0f, 34f);
        holder.setOrigin(Align.center);
        holder.setTransform(true);
        Image image = new Image(new TextureRegionDrawable(new TextureRegion(reelTextures.get(symbol))));
        image.setSize(REEL_WIDTH, REEL_HEIGHT);
        holder.addActor(image);
        // Cadre doré autour du rouleau quand il est dans la machine (le nom en or seul passait inaperçu).
        Image frame = new Image(new TextureRegionDrawable(new TextureRegion(hud.pixel)));
        frame.setColor(Palette.GOLD);
        frame.setBounds(-REEL_FRAME, -REEL_FRAME, REEL_WIDTH + REEL_FRAME * 2f, REEL_HEIGHT + REEL_FRAME * 2f);
        frame.setTouchable(Touchable.disabled);
        holder.addActorBefore(image, frame);
        reelFrames.put(symbol, frame);
        Label state = new Label(symbol.getDisplayName(), new Label.LabelStyle(countFont, Color.WHITE));
        state.setAlignment(Align.center);
        state.setBounds(0f, 0f, REEL_WIDTH, 30f);
        fitReelName(state, symbol.getDisplayName(), REEL_WIDTH - 4f, REEL_NAME_MAX_HEIGHT);
        cell.addActor(holder);
        cell.addActor(state);
        reelStates.put(symbol, state);

        cell.addListener(new ClickListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer != -1) return;
                holder.clearActions();
                holder.addAction(Actions.scaleTo(HOVER_SCALE, HOVER_SCALE, 0.1f, Interpolation.pow2Out));
                Vector2 pos = holder.localToStageCoordinates(new Vector2(0f, REEL_HEIGHT + 8f));
                tooltip.show(symbol.getDisplayName(), ReelShop.describe(symbol), pos.x, pos.y);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                if (pointer != -1) return;
                holder.clearActions();
                holder.addAction(Actions.scaleTo(1f, 1f, 0.1f, Interpolation.pow2Out));
                tooltip.hide();
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (machineDraft.contains(symbol)) {
                    machineDraft.remove(symbol);
                    clickSound.play();
                    refresh();
                } else {
                    addReel(symbol, holder);
                }
            }
        });
        return cell;
    }

    /**
     * Fait tenir le nom d'un rouleau dans sa case, au lieu de déborder sur les voisins
     * (ex : « Apôtre de la Chance », « Apostle of Luck ») : taille normale s'il tient ;
     * sinon, s'il faudrait trop le réduire sur une ligne, coupé en deux lignes au mot
     * le plus proche du milieu ; dans tous les cas réduit juste ce qu'il faut.
     */
    static void fitReelName(Label label, String name, float maxWidth, float maxHeight) {
        label.setWrap(false);
        label.setText(name);
        SidePanel.fitWidth(label, maxWidth);
        float oneLine = label.getFontScaleX();
        int split = middleSpace(name);
        if (oneLine >= TWO_LINES_BELOW || split < 0) return;
        label.setFontScale(1f);
        label.setText(name.substring(0, split) + "\n" + name.substring(split + 1));
        float twoLines = Math.min(1f, Math.min(maxWidth / label.getPrefWidth(), maxHeight / label.getPrefHeight()));
        if (twoLines > oneLine) {
            label.setFontScale(twoLines);
        } else {
            label.setText(name);
            label.setFontScale(oneLine);
        }
    }

    /** @return l'espace de {@code name} le plus proche du milieu, ou -1 s'il n'y en a pas. */
    static int middleSpace(String name) {
        int best = -1;
        for (int i = name.indexOf(' '); i >= 0; i = name.indexOf(' ', i + 1)) {
            if (best < 0 || Math.abs(i - name.length() / 2f) < Math.abs(best - name.length() / 2f)) best = i;
        }
        return best;
    }

    /** Place le rouleau {@code symbol} dans la machine, ou dit pourquoi ce n'est pas possible. */
    private void addReel(Symbol symbol, Actor feedback) {
        String problem = machineDraft.addProblem(symbol);
        if (problem != null) {
            refuse(problem, feedback);
            return;
        }
        machineDraft.add(symbol);
        dealSound.play();
        refresh();
    }

    // -------------------------------------------------------------------------
    // Collection
    // -------------------------------------------------------------------------

    /**
     * Case d'une carte de la collection : son image et, dessous, « dans le deck /
     * au plus ». Clic gauche : ajoute un exemplaire ; clic droit : en retire un.
     */
    private Group buildCell(Card card) {
        Group cell = new Group();
        cell.setSize(CARD_WIDTH, CARD_HEIGHT + 34f);
        Group holder = new Group();
        holder.setSize(CARD_WIDTH, CARD_HEIGHT);
        holder.setPosition(0f, 34f);
        holder.setOrigin(Align.center);
        holder.setTransform(true);
        Image image = new Image(new TextureRegionDrawable(new TextureRegion(cardTextures.get(card))));
        image.setSize(CARD_WIDTH, CARD_HEIGHT);
        holder.addActor(image);
        Label count = new Label("", new Label.LabelStyle(countFont, Color.WHITE));
        count.setAlignment(Align.center);
        count.setBounds(0f, 0f, CARD_WIDTH, 30f);
        cell.addActor(holder);
        cell.addActor(count);
        cellCounts.put(card.getId(), count);

        // « FUSIONNER », en bas de la carte, quand elle peut devenir une carte « + ».
        Group upgrade = new Group();
        upgrade.setBounds(0f, 0f, CARD_WIDTH, 34f);
        Image band = new Image(new TextureRegionDrawable(new TextureRegion(hud.pixel)));
        band.setColor(0.12f, 0.07f, 0.02f, 0.88f);
        band.setSize(CARD_WIDTH, 34f);
        Label upgradeText = new Label(Lang.t("FUSIONNER"), new Label.LabelStyle(upgradeFont, Color.WHITE));
        upgradeText.setColor(Palette.GOLD);
        upgradeText.setAlignment(Align.center);
        upgradeText.setBounds(0f, 2f, CARD_WIDTH, 30f);
        upgrade.addActor(band);
        upgrade.addActor(upgradeText);
        upgrade.setVisible(false);
        holder.addActor(upgrade);
        cellUpgrades.put(card.getId(), upgrade);

        // « NOUVEAU », en haut de la carte, tant qu'elle n'a pas été vue à la Table (2026-12-02).
        if (profile.isNewCard(card.getId())) {
            Image newBand = new Image(new TextureRegionDrawable(new TextureRegion(hud.pixel)));
            newBand.setColor(0.55f, 0.08f, 0.08f, 0.92f);
            newBand.setBounds(0f, CARD_HEIGHT - 30f, CARD_WIDTH, 30f);
            newBand.setTouchable(Touchable.disabled);
            Label newText = new Label(Lang.t("NOUVEAU"), new Label.LabelStyle(upgradeFont, Color.WHITE));
            newText.setColor(Palette.GOLD);
            newText.setAlignment(Align.center);
            newText.setBounds(0f, CARD_HEIGHT - 29f, CARD_WIDTH, 28f);
            newText.setTouchable(Touchable.disabled);
            holder.addActor(newBand);
            holder.addActor(newText);
        }

        ClickListener listener = new ClickListener(-1) {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer != -1) return;
                holder.clearActions();
                holder.addAction(Actions.scaleTo(HOVER_SCALE, HOVER_SCALE, 0.1f, Interpolation.pow2Out));
                Vector2 pos = holder.localToStageCoordinates(new Vector2(0f, CARD_HEIGHT + 8f));
                tooltip.show(card.getName(), card.getDescription(), pos.x, pos.y);
                if (upgrade.isVisible()) upgradeText.setColor(Color.WHITE);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                if (pointer != -1) return;
                holder.clearActions();
                holder.addAction(Actions.scaleTo(1f, 1f, 0.1f, Interpolation.pow2Out));
                tooltip.hide();
                upgradeText.setColor(Palette.GOLD);
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (upgrade.isVisible() && event.getTarget().isDescendantOf(upgrade)) openUpgrade(card);
                else if (event.getButton() == Input.Buttons.RIGHT) removeCard(card.getId());
                else addCard(card.getId(), holder);
            }
        };
        cell.addListener(listener);
        return cell;
    }

    /** Crée une case par carte de la collection, rangées selon le tri choisi. */
    private void buildCollection() {
        cards.clear();
        cells.clear();
        cellsById.clear();
        cellCounts.clear();
        cellUpgrades.clear();
        for (String id : profile.getCollection().keySet()) cards.put(id, factory.apply(id));
        for (Card card : cards.values()) cellsById.put(card.getId(), buildCell(card));
        sortCollection();
    }

    /** Ouvre la fenêtre de fusion de la carte {@code card} en sa version « + ». */
    private void openUpgrade(Card card) {
        String id = card.getId();
        Card plus = factory.apply(Card.upgradedId(id));
        tooltip.hide();
        String cost = Lang.f("Prix : {0}. Tu as {1}.", Money.formatPrice(Card.UPGRADE_PRICE),
            profile.formatWealth());
        upgradeOverlay.show(card, cardTextures.get(card), plus, cardTextures.get(plus), cost, profile.upgradeProblem(id), () -> {
            if (!profile.upgradeCard(id)) return;
            draft.afterUpgrade(id);
            buildCollection();
            refresh();
        }, () -> stage.setScrollFocus(scroll));
    }

    /** Ajoute un exemplaire de la carte {@code id} au deck, ou dit pourquoi ce n'est pas possible. */
    private void addCard(String id, Actor feedback) {
        String problem = draft.addProblem(id);
        if (problem != null) {
            refuse(problem, feedback);
            return;
        }
        draft.add(id);
        dealSound.play();
        refresh();
    }

    /** Refus : bruitage, explication sous la liste, et {@code feedback} qui tremble. */
    private void refuse(String problem, Actor feedback) {
        refuseSound.play();
        hint.setText(problem + ".");
        hint.setColor(REFUSED);
        feedback.clearActions();
        feedback.addAction(Actions.sequence(
            Actions.moveBy(-6f, 0f, 0.04f), Actions.moveBy(12f, 0f, 0.08f), Actions.moveBy(-6f, 0f, 0.04f),
            Actions.scaleTo(HOVER_SCALE, HOVER_SCALE, 0f)));
    }

    /** Retire un exemplaire de la carte {@code id} du deck. */
    private void removeCard(String id) {
        if (!draft.remove(id)) return;
        clickSound.play();
        refresh();
    }

    // -------------------------------------------------------------------------
    // Deck
    // -------------------------------------------------------------------------

    /** Met à jour les compteurs de la collection, le compteur du deck, sa liste et le bouton « Enregistrer ». */
    private void refresh() {
        for (Map.Entry<String, Label> entry : cellCounts.entrySet()) {
            String id = entry.getKey();
            int inDeck = draft.getCopies(id), max = draft.getMaxCopies(id);
            Label count = entry.getValue();
            count.setText(inDeck + " / " + max);
            count.setColor(inDeck >= max ? Palette.GOLD : inDeck > 0 ? Color.WHITE : Palette.CREAM);
            cellUpgrades.get(id).setVisible(profile.upgradeOffer(id) == null); // même sans les pièces : la fenêtre dit le prix
        }
        for (String id : cards.keySet()) {
            // Les cartes déjà dans le deck (ou dont l'autre version, normale ou « + », y est) s'assombrissent.
            Group holder = (Group) cellsById.get(id).getChildren().first();
            boolean usedUp = draft.getCopies(id) >= draft.getMaxCopies(id)
                || PlayerProfile.inDeckAnyVersion(draft.getCopies(), id);
            holder.setColor(usedUp ? USED_UP : Color.WHITE);
        }

        refreshMachine();
        refreshRanks();
        refreshPrestige();
        for (int i = 0; i < slotButtons.size(); i++) slotButtons.get(i).setColor(i == editingSlot ? Color.WHITE : OTHER_SLOT);
        saveButton.setDisabled(!draft.isComplete() || !machineDraft.isComplete());
        hint.setColor(Color.WHITE);
        if (tab == Tab.RANK) {
            hint.setText(chosenRank == profile.getActiveRank() ? Lang.t("Clique sur un rang acquis pour jouer avec.")
                : Lang.t("Enregistre pour jouer avec ce rang."));
        } else if (tab == Tab.PRESTIGE) {
            hint.setText(chosenPrestige == profile.getActivePrestige() ? Lang.t("Clique sur un Prestige atteint pour jouer avec.")
                : Lang.t("Enregistre pour jouer avec ce Prestige."));
        } else if (tab == Tab.REELS) {
            int reels = machineDraft.size();
            counter.setText(reels + " / " + Symbol.MACHINE_SIZE);
            counter.setColor(machineDraft.isComplete() ? Palette.GOLD : REFUSED);
            int missing = Symbol.MACHINE_SIZE - reels;
            hint.setText(machineDraft.isComplete() ? (draft.isComplete() ? Lang.t("La machine est prête.") : Lang.t("La machine est prête. Le deck n'est pas complet."))
                : Lang.n(missing, "Encore {0} rouleau à choisir.", "Encore {0} rouleaux à choisir.", missing));
        } else {
            int size = draft.size();
            counter.setText(size + " / " + PlayerProfile.DECK_SIZE);
            counter.setColor(draft.isComplete() ? Palette.GOLD : REFUSED);
            hint.setText(draft.isComplete() ? (machineDraft.isComplete() ? Lang.t("Le deck est prêt.") : Lang.t("Le deck est prêt. La machine n'est pas complète."))
                : size < PlayerProfile.DECK_SIZE ? Lang.n(PlayerProfile.DECK_SIZE - size, "Encore {0} carte à choisir.",
                    "Encore {0} cartes à choisir.", PlayerProfile.DECK_SIZE - size)
                : Lang.t("Clic droit : retirer une carte."));
        }

        deckList.clearChildren();
        Label.LabelStyle style = new Label.LabelStyle(rowFont, Color.WHITE);
        for (Map.Entry<String, Card> entry : cards.entrySet()) {
            int copies = draft.getCopies(entry.getKey());
            if (copies <= 0) continue;
            String id = entry.getKey();
            Label row = new Label("x" + copies + "   " + entry.getValue().getName(), style);
            row.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1) row.setColor(REFUSED);
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    super.exit(event, x, y, pointer, toActor);
                    if (pointer == -1) row.setColor(Color.WHITE);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) { removeCard(id); }
            });
            deckList.add(row).left().height(DECK_ROW).row();
        }
        fillSheet();
        layout();
    }

    /** Passe de la liste du deck à sa fiche, et retour. */
    private void toggleSheet() {
        sheetShown = !sheetShown;
        sheetButton.setText(sheetShown ? Lang.t("Liste") : Lang.t("Fiche"));
        showTab(tab);
        refresh();
    }

    /**
     * Remplit la fiche du deck : cartes par famille (suite) et par archétype, cartes sans rang, puis les
     * combinaisons de poker que le deck peut former (voir {@link Combo}).
     */
    private void fillSheet() {
        deckSheet.clearChildren();
        deckSheet.top().left();
        Map<Card.Suit, Integer> suits = new java.util.EnumMap<>(Card.Suit.class);
        Map<fr.astratime.lucky.entities.Archetype, Integer> archetypes = new java.util.EnumMap<>(fr.astratime.lucky.entities.Archetype.class);
        Map<Integer, Integer> ranks = new java.util.TreeMap<>();
        Map<Object, Integer> colors = new java.util.HashMap<>(); // suite, ou archétype d'une carte numérotée
        int unranked = 0;
        int wild = 0; // Joker caméléon : il prend le rang et la couleur qui manquent
        for (Map.Entry<String, Card> entry : cards.entrySet()) {
            int copies = draft.getCopies(entry.getKey());
            if (copies <= 0) continue;
            Card card = entry.getValue();
            if (card.getSuit() != null) suits.merge(card.getSuit(), copies, Integer::sum);
            if (card.getArchetype() != null) archetypes.merge(card.getArchetype(), copies, Integer::sum);
            if (card.isWild()) wild += copies;
            else if (card.hasRank()) {
                ranks.merge(card.getRank(), copies, Integer::sum);
                colors.merge(card.comboColor(), copies, Integer::sum);
            } else unranked += copies;
        }
        Label.LabelStyle head = new Label.LabelStyle(rowFont, Palette.GOLD);
        Label.LabelStyle line = new Label.LabelStyle(hintFont, Color.WHITE);
        float width = DECK_WIDTH - PANEL_PAD * 2;

        sheetRow(Lang.t("Familles"), head, width, 0f);
        List<String> families = new ArrayList<>();
        for (Card.Suit suit : Card.Suit.values()) families.add(suitName(suit) + " " + suits.getOrDefault(suit, 0));
        sheetRow(String.join("   ", families), line, width, 4f);
        if (!archetypes.isEmpty()) {
            List<String> names = new ArrayList<>();
            archetypes.forEach((archetype, n) -> names.add(archetype.getDisplayName() + " " + n));
            sheetRow(String.join("   ", names), line, width, 4f);
        }
        if (wild > 0) sheetRow(Lang.f("Jokers caméléons (rang et couleur au choix) : {0}", wild), line, width, 4f);
        sheetRow(Lang.f("Cartes sans rang (pas de combinaison) : {0}", unranked), line, width, 16f);

        sheetRow(Lang.t("Combinaisons possibles"), head, width, 0f);
        int bestSameRank = ranks.values().stream().mapToInt(Integer::intValue).max().orElse(0) + wild;
        int bestFamily = colors.values().stream().mapToInt(Integer::intValue).max().orElse(0) + wild;
        boolean straight = false;
        for (int low = 1; low <= 12 && !straight; low++) { // l'As compte avant le 2 ou après le Roi
            int missing = 0;
            for (int r : new int[]{low, low + 1, low + 2 > 13 ? 1 : low + 2}) if (!ranks.containsKey(r)) missing++;
            straight = missing <= wild;
        }
        comboRow(Combo.PAIRE, bestSameRank >= 2, line, width);
        comboRow(Combo.BRELAN, bestSameRank >= 3, line, width);
        comboRow(Combo.CARRE, bestSameRank >= 4, line, width);
        comboRow(Combo.COULEUR, bestFamily >= 3, line, width);
        comboRow(Combo.SUITE, straight, line, width);
    }

    private void sheetRow(String text, Label.LabelStyle style, float width, float padBottom) {
        Label label = new Label(text, style);
        label.setWrap(true);
        deckSheet.add(label).left().width(width).padBottom(padBottom).row();
    }

    private void comboRow(Combo combo, boolean possible, Label.LabelStyle style, float width) {
        Label label = new Label(Lang.f("{0} (x{1}) : {2}", combo.getDisplayName(), Lang.decimal(combo.getFactor() == (int) combo.getFactor() ? String.valueOf((int) combo.getFactor()) : String.valueOf(combo.getFactor())),
            possible ? Lang.t("possible") : Lang.t("impossible avec ce deck")), style);
        label.setColor(possible ? Palette.GOLD : USED_UP);
        label.setWrap(true);
        deckSheet.add(label).left().width(width).padBottom(2f).row();
    }

    private static String suitName(Card.Suit suit) {
        return switch (suit) {
            case PIQUE   -> Lang.t("Pique");
            case COEUR   -> Lang.t("Coeur");
            case CARREAU -> Lang.t("Carreau");
            case TREFLE  -> Lang.t("Trèfle");
        };
    }

    /** Met à jour les cases des rouleaux (dans la machine ou non) et la liste de la machine. */
    private void refreshMachine() {
        for (Map.Entry<Symbol, Label> entry : reelStates.entrySet()) {
            boolean in = machineDraft.contains(entry.getKey());
            entry.getValue().setColor(in ? Palette.GOLD : USED_UP); // en or : dans la machine
            reelFrames.get(entry.getKey()).setVisible(in);
        }
        int index = 0;
        for (Symbol symbol : reelOrder) {
            Group holder = (Group) reelCells.get(index++).getChildren().first();
            holder.getChildren().peek().setColor(machineDraft.contains(symbol) ? Color.WHITE : USED_UP);
        }
        machineList.clearChildren();
        Label.LabelStyle style = new Label.LabelStyle(rowFont, Color.WHITE);
        for (Symbol symbol : machineDraft.getReels()) {
            Label row = new Label(symbol.getDisplayName() + "   " + ReelShop.describe(symbol), style);
            row.setEllipsis(true);
            row.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1) row.setColor(REFUSED);
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    super.exit(event, x, y, pointer, toActor);
                    if (pointer == -1) row.setColor(Color.WHITE);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) {
                    machineDraft.remove(symbol);
                    clickSound.play();
                    refresh();
                }
            });
            machineList.add(row).left().width(DECK_WIDTH - PANEL_PAD * 2).height(30f).row();
        }
    }

    /**
     * Modifie le deck de l'emplacement {@code slot} : son deck enregistré, ou le
     * deck en cours s'il est vide. Les changements non enregistrés de l'autre sont perdus.
     */
    private void selectSlot(int slot) {
        if (slot == editingSlot) return;
        editingSlot = slot;
        if (profile.isDeckSlotUsed(slot)) draft.load(profile.getDeckInSlot(slot));
        sortCollection();
        refresh();
    }

    /** Enregistre le deck (dans son emplacement, qui devient le deck joué) et la machine, et revient au menu principal. */
    private void onSave() {
        if (leaving || !draft.isComplete() || !machineDraft.isComplete() || !draft.save(editingSlot)
            || !machineDraft.save() || !profile.chooseRank(chosenRank) || !profile.choosePrestige(chosenPrestige)) return;
        leaveTo(() -> new MenuScreen(luckyGame));
    }

    /**
     * Retour au menu principal, sans enregistrer. S'il y a des changements, le Croupier
     * prévient d'abord (Astra, 2026-12-02) : enregistrer, partir quand même, ou rester.
     */
    @Override
    protected void onBack() {
        if (leaving) return;
        if (!hasUnsavedChanges()) {
            leaveTo(() -> new MenuScreen(luckyGame));
            return;
        }
        boolean savable = canSave();
        String text = savable
            ? Lang.t("Tu pars sans enregistrer. Tes changements de deck, de machine, de rang ou de Prestige seront perdus.")
            : Lang.t("Tu pars sans enregistrer. Ton deck ou ta machine n'est pas complet : tes changements seront perdus.");
        List<TextButton> choices = new ArrayList<>();
        if (savable) choices.add(buttons.createAction(Lang.t("Enregistrer"), clickSound, () -> {
            leaveGuide.stop();
            onSave();
        }));
        choices.add(buttons.create(Lang.t("Partir sans enregistrer"), clickSound, () -> {
            leaveGuide.stop();
            leaveTo(() -> new MenuScreen(luckyGame));
        }));
        choices.add(buttons.create(Lang.t("Rester"), clickSound, leaveGuide::stop));
        tooltip.hide();
        leaveGuide.toFront();
        leaveGuide.play(List.of(GuideOverlay.Step.say(text).buttons(choices.toArray(new TextButton[0]))), null);
    }

    /** {@code true} si le deck, la machine, le rang ou le Prestige diffèrent de ce qui est enregistré. */
    private boolean hasUnsavedChanges() {
        Map<String, Integer> savedDeck = !profile.isAdmin() && profile.isDeckSlotUsed(editingSlot)
            ? profile.getDeckInSlot(editingSlot) : profile.getDeck();
        return !draft.getCopies().equals(savedDeck)
            || (!profile.isAdmin() && editingSlot != profile.getDeckSlot())
            || !machineDraft.getReels().equals(profile.getMachine())
            || chosenRank != profile.getActiveRank()
            || chosenPrestige != profile.getActivePrestige();
    }

    /** {@code true} si « Enregistrer » marcherait : deck et machine complets et valides. */
    private boolean canSave() {
        return draft.isComplete() && machineDraft.isComplete() && profile.deckProblem(draft.getCopies()) == null;
    }

    private void leaveTo(Supplier<Screen> next) {
        if (leaving) return;
        tooltip.hide();
        profile.markCardsSeen(); // « NOUVEAU » disparaît : les cartes ont été vues
        goTo(next);
    }

    // -------------------------------------------------------------------------
    // Mise en page et cycle de vie
    // -------------------------------------------------------------------------

    @Override
    protected void layoutContent(float width, float height) {
        title.setPosition(MARGIN, height - TITLE_TOP - title.getHeight() / 2f);
        prestigeTab.setPosition(width - MARGIN - prestigeTab.getWidth(), height - TITLE_TOP - prestigeTab.getHeight() / 2f);
        rankTab.setPosition(prestigeTab.getX() - 20f - rankTab.getWidth(), prestigeTab.getY());
        reelsTab.setPosition(rankTab.getX() - 20f - reelsTab.getWidth(), rankTab.getY());
        deckTab.setPosition(reelsTab.getX() - 20f - deckTab.getWidth(), reelsTab.getY());

        float panelTop    = height - PANEL_TOP;
        float panelBottom = BOTTOM_SPACE;
        float panelHeight = panelTop - panelBottom;
        float deckX = width - MARGIN - DECK_WIDTH;
        float collectionWidth = deckX - MARGIN / 2f - MARGIN;
        collectionPanel.setBounds(MARGIN, panelBottom, collectionWidth, panelHeight);
        deckPanel.setBounds(deckX, panelBottom, DECK_WIDTH, panelHeight);

        collectionHead.pack();
        collectionHead.setPosition(MARGIN + PANEL_PAD, panelTop - PANEL_PAD - collectionHead.getHeight());
        sortButton.setPosition(MARGIN + collectionWidth - PANEL_PAD - sortButton.getWidth(),
            collectionHead.getY() + (collectionHead.getHeight() - sortButton.getHeight()) / 2f);
        filterButton.setPosition(sortButton.getX() - 16f - filterButton.getWidth(), sortButton.getY());
        float gridTop = collectionHead.getY() - 12f;
        float gridWidth = collectionWidth - PANEL_PAD * 2;
        int newColumns = Math.max(1, (int) ((gridWidth + CELL_GAP) / (CARD_WIDTH + CELL_GAP)));
        if (newColumns != columns || grid.getChildren().isEmpty()) {
            columns = newColumns;
            grid.clearChildren();
            for (int i = 0; i < cells.size(); i++) {
                grid.add(cells.get(i)).size(CARD_WIDTH, CARD_HEIGHT + 34f).pad(CELL_GAP / 2f);
                if ((i + 1) % columns == 0) grid.row();
            }
        }
        grid.top().left();
        scroll.setBounds(MARGIN + PANEL_PAD, panelBottom + PANEL_PAD, gridWidth, gridTop - panelBottom - PANEL_PAD);
        scroll.layout();
        int newReelColumns = Math.max(1, (int) ((gridWidth + CELL_GAP) / (REEL_WIDTH + CELL_GAP)));
        if (newReelColumns != reelColumns || reelGrid.getChildren().isEmpty()) {
            reelColumns = newReelColumns;
            reelGrid.clearChildren();
            for (int i = 0; i < reelCells.size(); i++) {
                reelGrid.add(reelCells.get(i)).size(REEL_WIDTH, REEL_HEIGHT + 34f).pad(CELL_GAP / 2f);
                if ((i + 1) % reelColumns == 0) reelGrid.row();
            }
        }
        reelGrid.top().left();
        reelScroll.setBounds(scroll.getX(), scroll.getY(), scroll.getWidth(), scroll.getHeight());
        reelScroll.layout();
        rankScroll.setBounds(scroll.getX(), scroll.getY(), scroll.getWidth(), scroll.getHeight());
        rankScroll.layout();
        prestigeScroll.setBounds(scroll.getX(), scroll.getY(), scroll.getWidth(), scroll.getHeight());
        prestigeScroll.layout();

        deckHead.pack();
        deckHead.setPosition(deckX + PANEL_PAD, panelTop - PANEL_PAD - deckHead.getHeight());
        counter.pack();
        counter.setPosition(deckX + DECK_WIDTH - PANEL_PAD - counter.getWidth(),
            deckHead.getY() + (deckHead.getHeight() - counter.getHeight()) / 2f);
        deckList.pack();
        deckList.setPosition(deckX + PANEL_PAD, deckHead.getY() - 20f - deckList.getHeight());
        deckSheet.pack();
        deckSheet.setPosition(deckX + PANEL_PAD, deckHead.getY() - 20f - deckSheet.getHeight());
        sheetButton.setPosition(deckX + DECK_WIDTH - PANEL_PAD - sheetButton.getWidth(), panelBottom + PANEL_PAD - 6f);
        machineList.pack();
        machineList.setPosition(deckX + PANEL_PAD, deckHead.getY() - 20f - machineList.getHeight());
        rankDetail.pack();
        rankDetail.setPosition(deckX + PANEL_PAD, deckHead.getY() - 20f - rankDetail.getHeight());
        prestigeDetail.pack();
        prestigeDetail.setPosition(deckX + PANEL_PAD, deckHead.getY() - 20f - prestigeDetail.getHeight());
        hint.setWrap(true);
        // sur l'onglet Deck, le bouton « Fiche » prend la droite de la ligne d'aide
        hint.setWidth(DECK_WIDTH - PANEL_PAD * 2 - (tab == Tab.DECK ? sheetButton.getWidth() + 12f : 0f));
        hint.setHeight(hint.getPrefHeight());
        hint.setPosition(deckX + PANEL_PAD, panelBottom + PANEL_PAD);

        float buttonY = (BOTTOM_SPACE - saveButton.getHeight()) / 2f;
        saveButton.setPosition(width - MARGIN - saveButton.getWidth(), buttonY);
        clearButton.setPosition(saveButton.getX() - 24f - clearButton.getWidth(), buttonY);
        starterButton.setPosition(clearButton.getX() - 24f - starterButton.getWidth(), buttonY);
        classicButton.setPosition(clearButton.getX() - 24f - classicButton.getWidth(), buttonY);
        backButton.setPosition(MARGIN, buttonY);
        tutorialButton.setPosition(backButton.getX() + backButton.getWidth() + 20f, buttonY);
        // Les emplacements de deck, à gauche des boutons du deck.
        for (int i = slotButtons.size() - 1; i >= 0; i--) {
            float right = i == slotButtons.size() - 1 ? starterButton.getX() - 48f : slotButtons.get(i + 1).getX() - 12f;
            slotButtons.get(i).setPosition(right - SLOT_WIDTH, buttonY);
        }
        upgradeOverlay.layout(width, height);
    }

    /** Échap referme l'amélioration d'une carte, sinon revient au menu principal sans enregistrer. */
    @Override
    protected boolean onKey(int keycode) {
        if (keycode != Input.Keys.ESCAPE) return false;
        clickSound.play();
        if (leaveGuide.isActive()) leaveGuide.stop();
        else if (upgradeOverlay.isShown()) upgradeOverlay.hide();
        else onBack();
        return true;
    }

    @Override
    public void show() {
        super.show();
        stage.setScrollFocus(scrollOf(tab));
    }



    @Override
    public void dispose() {
        super.dispose();
        firstVisit.dispose();
        croupierPortrait.dispose();
        reelTextures.values().forEach(Texture::dispose);
        tooltip.dispose();
        dealSound.dispose();
        refuseSound.dispose();
        upgradeSound.dispose();
        upgradeOverlay.dispose();
        Fonts.release(headFont);
        Fonts.release(counterFont);
        Fonts.release(countFont);
        Fonts.release(rowFont);
        Fonts.release(hintFont);
        Fonts.release(upgradeFont);
    }
}
