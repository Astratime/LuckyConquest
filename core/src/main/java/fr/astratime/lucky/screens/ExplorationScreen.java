package fr.astratime.lucky.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import fr.astratime.lucky.input.KeyboardNavigation;
import fr.astratime.lucky.LuckyGame;
import fr.astratime.lucky.assets.CardTextures;
import fr.astratime.lucky.assets.EnemyTextures;
import fr.astratime.lucky.assets.ExplorationArt;
import fr.astratime.lucky.assets.Fonts;
import fr.astratime.lucky.assets.Palette;
import fr.astratime.lucky.assets.Textures;
import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.exploration.Dungeon;
import fr.astratime.lucky.entities.exploration.DungeonRun;
import fr.astratime.lucky.entities.exploration.HardExploration;
import fr.astratime.lucky.entities.enemy.EnemyKind;
import fr.astratime.lucky.entities.exploration.Rival;
import fr.astratime.lucky.entities.exploration.Place;
import fr.astratime.lucky.entities.exploration.PlaceRule;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.loaders.CardLoader;
import fr.astratime.lucky.progress.PlayerProfile;
import fr.astratime.lucky.progress.CoinRewards;
import fr.astratime.lucky.progress.Money;
import fr.astratime.lucky.views.DungeonRewardsOverlay;
import fr.astratime.lucky.views.MapLife;
import fr.astratime.lucky.views.MenuOption;
import fr.astratime.lucky.views.SidePanel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import java.util.Map;
import java.util.function.Function;

/**
 * Exploration : choix d'un lieu, puis d'un donjon sur sa carte, devant le décor
 * du casino assombri (comme la Tour des épreuves).
 *
 * À gauche, un panneau liste les lieux à explorer ; à droite, la carte du lieu
 * sélectionné, avec l'entrée de chacun de ses donjons (Pique, Trèfle, Cœur,
 * Carreau). Un clic sur une entrée (ou les flèches) choisit le donjon : son
 * nom, son récit, ses ennemis et le contenu de son coffre s'affichent à côté de
 * la carte. « Entrer » (ou Entrée, ou un second clic) lance ses deux combats
 * (voir {@link DungeonRun}, {@link GameScreen}). Échap ou « Retour » ramène au
 * menu principal.
 */
public class ExplorationScreen extends CasinoMenuScreen {

    private static final String CHIP_PATH   = "menu/chip_spin.png";

    private static final float TITLE_TOP    = 110f;    // du haut de l'écran au centre du titre
    private static final float LIST_WIDTH   = 420f;
    private static final float ROW_WIDTH    = 340f;
    private static final float ROW_HEIGHT   = 76f;
    private static final float ROW_GAP      = 18f;
    private static final float PANEL_PAD    = 40f;
    private static final float PANEL_TOP    = 210f;    // du haut de l'écran au haut des panneaux
    private static final float BOTTOM_SPACE = 130f;    // sous les panneaux : boutons
    private static final float INFO_WIDTH   = 300f;    // colonne du donjon choisi, à droite de la carte
    private static final float GATE_HOVER   = 1.12f;
    private static final float RULE_GAP     = 24f;     // entre le bas de la carte et la règle du lieu
    /** Opacité du nom d'un lieu fermé, dans la liste. */
    private static final float LOCKED_ALPHA = 0.4f;
    /** Teinte de la carte et des entrées d'un lieu fermé. */
    private static final Color LOCKED_TINT  = new Color(0.35f, 0.35f, 0.4f, 1f);
    /** Taille de la pastille « vaincu », en part de la taille d'une entrée de donjon. */
    private static final float BADGE_SHARE  = 0.42f;
    /** Taille de la pastille d'un lieu entièrement vidé, dans la liste. */
    private static final float ROW_BADGE    = 36f;
    /** Bord du panneau de la liste : les lieux qui défilent disparaissent sous lui. */
    private static final float LIST_BORDER  = 14f;
    /** Barre de défilement de la liste, collée au bord droit du panneau. */
    private static final float LIST_BAR     = 6f;
    /** Pierres de la cagnotte du lieu, à droite de son nom. */
    private static final float POT_ICON_HEIGHT = 32f;
    private static final float POT_ICON_GAP    = 10f;

    /** Première visite : le Croupier présente l'écran. */
    private final FirstVisitGuide firstVisit;
    private final CardTextures    cardTextures = assets.cardTextures();
    private final EnemyTextures   enemyTextures = assets.enemyTextures();
    private final Texture         chipTexture = new Texture(Gdx.files.internal(CHIP_PATH));
    /** Pastille verte cochée : donjon dont le roi est battu, lieu dont les quatre rois le sont. */
    private final Texture         badgeTexture = Textures.clearedBadge();
    private final BitmapFont      rowFont   = Fonts.jersey(50, Color.WHITE, 4f, Palette.TEXT_SHADE);
    private final BitmapFont      placeFont = Fonts.jersey(64, Palette.GOLD, 5f, Palette.TEXT_SHADE);
    private final BitmapFont      nameFont  = Fonts.jersey(44, Palette.GOLD, 3f, Palette.TEXT_SHADE);
    private final BitmapFont      bodyFont  = Fonts.jersey(30, Color.WHITE, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      gateFont  = Fonts.jersey(26, Color.WHITE, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      ruleFont  = Fonts.jersey(32, Palette.GOLD, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      ruleBody  = Fonts.jersey(28, Color.WHITE, 2f, Palette.TEXT_SHADE);
    /** Nom de chaque carte, par id, pour le contenu des coffres. */
    private final Map<String, String> cardNames;

    private final Image            listPanel;
    private final Image            detailPanel;
    private final List<MenuOption> rows = new ArrayList<>();
    private final Label            placeLabel;
    private final Image            mapFrame;
    private final Image            map;
    /** Petits mouvements sur la carte (quelques lieux pour l'instant). */
    private final MapLife          mapLife;
    private final List<Image>      gates = new ArrayList<>();
    private final List<Label>      gateLabels = new ArrayList<>();
    /** Pastilles des donjons vaincus du lieu montré (suivent leur entrée, voir {@link #badgeFor}). */
    private final List<Image>      badges = new ArrayList<>();
    /** Cagnotte du Jeu bonus du lieu montré : ses trois pierres et son montant. */
    private final Image potIcon;
    private final Label potText;
    /** Dans la liste, à droite de chaque lieu ouvert : donjons vidés « 2/4 », ou une pastille s'ils le sont tous. */
    private final List<Label>      rowCounts = new ArrayList<>();
    private final List<Image>      rowBadges = new ArrayList<>();
    /** Les lignes des lieux, qui défilent quand elles ne tiennent pas dans le panneau (Astra, 2026-11-23). */
    private final Group            listContent = new Group();
    private final ScrollPane       listScroll;
    private final Image            listRail;
    private final Image            listKnob;
    private final Label            dungeonName;
    private final Label            dungeonText;
    /** Sous la carte : le nom de la règle du lieu, puis ce qu'elle fait. */
    private final Label            ruleName;
    private final Label            ruleText;
    private final TextButton       enterButton;
    private final TextButton       backButton;
    /** Choix rapide du deck joué parmi les emplacements enregistrés à la Table du croupier. */
    private final TextButton       deckButton;
    /** Mode ADMIN : choix du combat où la descente commence (le soldat ou le roi). */
    private final TextButton       fightButton;
    /** Rejoue la présentation du Croupier. */
    private final TextButton       tutorialButton;
    private final TextButton       rewardsButton;
    /** Bascule entre le mode normal et l'Exploration difficile (ouverte une fois le Désert vidé). */
    private final TextButton       modeButton;
    private final DungeonRewardsOverlay rewards;
    /** Exploration difficile choisie (voir {@link HardExploration}). */
    private boolean hard;

    private Place   place = Place.values()[0];
    /** Profil du joueur : les donjons vidés ouvrent les lieux suivants. */
    private final PlayerProfile profile;
    private int     selected = -1;   // donjon choisi sur la carte, -1 : aucun
    /** Mode ADMIN : combat choisi dans le donjon (0 : le soldat, 1 : le soldat doré, 2 : le roi). */
    private int     fight;
    /** Choix du mode ADMIN : le soldat, le soldat doré, le roi. */
    private static final int ADMIN_FIGHTS = 3, GOLDEN_FIGHT = 1;
    private float   mapScale = 4f;

    /**
     * Écran de l'Exploration ouvert depuis le menu : sur le dernier donjon où le joueur est
     * entré, dans le même mode (2026-12-02), plutôt que toujours sur le premier lieu.
     */
    public ExplorationScreen(LuckyGame luckyGame) {
        this(luckyGame, luckyGame.getProfile().getLastDungeon(), luckyGame.getProfile().isLastDungeonHard());
    }

    /**
     * Écran de l'Exploration ouvert sur le lieu de {@code played}, ce donjon choisi :
     * au retour d'un combat, celui qui vient d'être joué ({@code null} : le premier lieu).
     */
    public ExplorationScreen(LuckyGame luckyGame, Dungeon played) {
        this(luckyGame, played, false);
    }

    /** Comme {@link #ExplorationScreen(LuckyGame, Dungeon)}, en Exploration difficile si {@code hardMode} (si elle est ouverte). */
    public ExplorationScreen(LuckyGame luckyGame, Dungeon played, boolean hardMode) {
        super(luckyGame, Lang.t("EXPLORATION"), 96, VEIL_ALPHA);
        if (played != null) place = Place.of(played);
        this.profile   = luckyGame.getProfile();
        this.hard      = hardMode && profile.isExplorationHardOpen();
        Function<String, Card> factory = CardLoader.cardFactory();
        cardNames = new HashMap<>();
        for (Place p : Place.values()) {
            for (Dungeon dungeon : p.getDungeons()) {
                for (Dungeon.Loot loot : dungeon.getLoot()) cardNames.put(loot.cardId(), factory.apply(loot.cardId()).getName());
            }
        }
        TextureRegionDrawable pixel = new TextureRegionDrawable(new TextureRegion(hud.pixel));
        listPanel   = new Image(hud.panelDrawable());
        detailPanel = new Image(hud.panelDrawable());
        listPanel.setTouchable(Touchable.disabled);
        detailPanel.setTouchable(Touchable.disabled);

        Label.LabelStyle rowStyle = new Label.LabelStyle(rowFont, Color.WHITE);
        Place[] places = Place.values();
        for (int i = 0; i < places.length; i++) {
            Place rowPlace = places[i];
            MenuOption row = new MenuOption(rowPlace.getShortName(), rowStyle, hud.insetDrawable(),
                new TextureRegion(chipTexture), ROW_WIDTH, ROW_HEIGHT);
            row.setSelected(rowPlace == place);
            row.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) { selectPlace(rowPlace); }
            });
            rows.add(row);
            Label count = new Label("", new Label.LabelStyle(gateFont, Palette.CREAM));
            count.setTouchable(Touchable.disabled);
            rowCounts.add(count);
            Image rowBadge = pixelImage(badgeTexture);
            rowBadge.setTouchable(Touchable.disabled);
            rowBadges.add(rowBadge);
        }
        refreshRows();
        rows.forEach(listContent::addActor);
        rowCounts.forEach(listContent::addActor);
        rowBadges.forEach(listContent::addActor);
        // Sans style : la barre est dessinée à part, dans le panneau (la zone qui défile déborde
        // du panneau pour garder les jetons du lieu choisi).
        listScroll = new ScrollPane(listContent);
        listScroll.setScrollingDisabled(true, false);
        listScroll.setOverscroll(false, true);
        listScroll.setFadeScrollBars(false);
        listScroll.setCancelTouchFocus(true);
        SidePanel.addWheelFocus(listScroll);
        listRail = new Image(pixel);
        listRail.setColor(0f, 0f, 0f, 0.35f);
        listRail.setTouchable(Touchable.disabled);
        listKnob = new Image(pixel) {
            @Override
            public void act(float delta) {
                super.act(delta);
                placeListKnob();
            }
        };
        listKnob.setColor(Palette.TEXT_TITLE);
        listKnob.setTouchable(Touchable.disabled);

        placeLabel = new Label("", new Label.LabelStyle(placeFont, Color.WHITE));
        potIcon = new Image(new TextureRegionDrawable(new TextureRegion(hud.iconPot)));
        potIcon.setTouchable(Touchable.disabled);
        potText = new Label("", new Label.LabelStyle(ruleFont, Color.WHITE));
        potText.setTouchable(Touchable.disabled);
        mapFrame   = new Image(hud.insetDrawable());
        map        = new Image(new TextureRegionDrawable(new TextureRegion(enemyTextures.explorationMap(place))));
        map.setTouchable(Touchable.disabled);
        mapLife    = new MapLife(new TextureRegion(hud.pixel));
        dungeonName = new Label("", new Label.LabelStyle(nameFont, Color.WHITE));
        dungeonName.setWrap(true);
        dungeonText = new Label("", new Label.LabelStyle(bodyFont, Color.WHITE));
        dungeonText.setWrap(true);
        dungeonText.setAlignment(Align.topLeft);
        ruleName = new Label("", new Label.LabelStyle(ruleFont, Color.WHITE));
        ruleText = new Label("", new Label.LabelStyle(ruleBody, Color.WHITE));
        ruleText.setWrap(true);
        ruleText.setAlignment(Align.topLeft);
        enterButton = buttons.createAction(Lang.t("Entrer"), clickSound, this::launch);
        backButton  = buttons.create(Lang.t("Retour"), clickSound, this::onBack);
        tutorialButton = buttons.create(Lang.t("Tutoriel"), clickSound, this::replayGuide);
        rewardsButton  = buttons.create(Lang.t("Récompenses"), clickSound, this::showRewards);
        rewards = new DungeonRewardsOverlay(stage, hud, cardTextures, factory);
        deckButton  = buttons.create(deckText(), clickSound, this::nextDeck);
        // Un seul deck enregistré (ou le mode ADMIN, qui a le sien) : rien à choisir.
        deckButton.setVisible(!profile.isAdmin() && profile.nextUsedDeckSlot(profile.getDeckSlot()) != profile.getDeckSlot());
        fightButton = buttons.create("", clickSound, this::nextFight);
        fightButton.setVisible(profile.isAdmin());
        modeButton = buttons.create(modeText(), clickSound, this::toggleMode);
        modeButton.setVisible(profile.isExplorationHardOpen());
        stage.addActor(listPanel);
        stage.addActor(detailPanel);
        stage.addActor(listScroll);
        stage.addActor(listRail);
        stage.addActor(listKnob);
        stage.addActor(placeLabel);
        stage.addActor(potIcon);
        stage.addActor(potText);
        stage.addActor(mapFrame);
        stage.addActor(map);
        stage.addActor(mapLife); // les petits mouvements de la carte, sous les entrées des donjons
        stage.addActor(dungeonName);
        stage.addActor(dungeonText);
        stage.addActor(ruleName);
        stage.addActor(ruleText);
        stage.addActor(enterButton);
        stage.addActor(deckButton);
        stage.addActor(fightButton);
        stage.addActor(backButton);
        stage.addActor(tutorialButton);
        stage.addActor(rewardsButton);
        stage.addActor(modeButton);
        stage.addActor(rewards.getActor());
        reveal();

        selectPlace(place);
        if (played != null) selectDungeon(place.getDungeons().indexOf(played), false);
        firstVisit = new FirstVisitGuide(stage, hud, clickSound, luckyGame.getProfile(), PlayerProfile.GUIDE_EXPLORATION,
            Lang.t("L'Exploration. Choisis un lieu, puis un de ses donjons."),
            Lang.t("Dans chaque donjon, un soldat, puis son roi. Bats le roi : son coffre s'ouvre. Une carte et des "
                + "pièces."),
            Lang.t("Seuls ces combats rapportent des pièces. Vide les quatre donjons d'un lieu pour ouvrir le "
                + "suivant."),
            Lang.t("Chaque lieu a sa règle et sa cagnotte. Récompenses : ce que chaque donjon peut te donner."),
            Lang.t("Perdu ? Tu gardes une part de tes gains. Un lieu sous celui de ton rang rapporte moins de pièces."),
            Lang.t("Vide le dernier lieu : le mode difficile s'ouvre. Plus dur, il rapporte plus et ouvre le Prestige."));
        fade.toFront();
    }

    // -------------------------------------------------------------------------
    // Sélection et lancement
    // -------------------------------------------------------------------------

    /** Montre la carte de {@code newPlace} et l'entrée de ses donjons. */
    private void selectPlace(Place newPlace) {
        place = newPlace;
        for (int i = 0; i < rows.size(); i++) rows.get(i).setSelected(Place.values()[i] == place);
        placeLabel.setText(hard ? Lang.f("{0} · DIFFICILE", place.getName().toUpperCase()) : place.getName().toUpperCase());
        // La cagnotte du Jeu bonus de ce lieu, partagée par ses donjons, à récupérer au prochain Jeu bonus
        // (celle du mode difficile à part).
        potText.setText(Lang.f("Cagnotte : {0}", Lang.big(profile.getPot(place, hard).getAmount())));
        potIcon.setVisible(isOpen(place));
        potText.setVisible(isOpen(place));
        PlaceRule rule = place.getRule();
        boolean hasRule = rule != PlaceRule.NONE;
        ruleName.setText(hasRule ? Lang.f("Règle du lieu : {0}", rule.getName()) : "");
        ruleText.setText(hasRule ? rule.getDescription() : "");
        ruleName.setVisible(hasRule);
        ruleText.setVisible(hasRule);
        ((TextureRegionDrawable) map.getDrawable()).setRegion(new TextureRegion(enemyTextures.explorationMap(place)));
        boolean open = isOpen(place);
        mapLife.setPlace(open ? place : null); // un lieu fermé reste immobile
        map.setColor(open ? Color.WHITE : LOCKED_TINT);
        gates.forEach(Actor::remove);
        gateLabels.forEach(Actor::remove);
        badges.forEach(Actor::remove);
        gates.clear();
        gateLabels.clear();
        badges.clear();
        List<Dungeon> dungeons = place.getDungeons();
        for (int i = 0; i < dungeons.size(); i++) {
            int index = i;
            Dungeon dungeon = dungeons.get(i);
            Image gate = new Image(new TextureRegionDrawable(new TextureRegion(enemyTextures.gate(dungeon))));
            if (!open) gate.setColor(LOCKED_TINT);
            gate.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer != -1) return;
                    hoverSound.play();
                    if (isOpen(place)) gate.setColor(Palette.GOLD_PALE);
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    super.exit(event, x, y, pointer, toActor);
                    if (pointer == -1) gate.setColor(isOpen(place) ? Color.WHITE : LOCKED_TINT);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (rewards.isShown()) return;
                    if (selected == index) {
                        clickSound.play();
                        launch();
                    } else {
                        selectDungeon(index, false);
                    }
                }
            });
            // Clic droit : le détail de ses récompenses (pièces, cartes du coffre et leurs effets).
            ClickListener rightClick = new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    selectDungeon(index, false);
                    clickSound.play();
                    showRewards();
                }
            };
            rightClick.setButton(Input.Buttons.RIGHT);
            gate.addListener(rightClick);
            Label label = new Label(dungeon.getShortName(), new Label.LabelStyle(gateFont, Color.WHITE));
            label.setAlignment(Align.center);
            label.setTouchable(Touchable.disabled);
            gates.add(gate);
            gateLabels.add(label);
            stage.addActor(gate);
            stage.addActor(label);
            if (profile.isCleared(dungeon, hard)) {
                Image badge = badgeFor(gate);
                badges.add(badge);
                stage.addActor(badge);
            }
        }
        if (firstVisit != null) firstVisit.toFront(); // les portes passent sous le Croupier
        fade.toFront();
        selected = -1;
        selectDungeon(0, false);
    }

    /** Choisit le donjon {@code index} de la carte : son entrée s'agrandit, ses informations s'affichent. */
    private void selectDungeon(int index, boolean sound) {
        if (index == selected) return;
        if (sound) hoverSound.play();
        selected = index;
        Dungeon dungeon = place.getDungeons().get(index);
        for (int i = 0; i < gates.size(); i++) {
            gates.get(i).setScale(i == index ? GATE_HOVER : 1f);
            gateLabels.get(i).setColor(i == index ? Palette.GOLD : Color.WHITE);
        }
        dungeonName.setText(dungeon.getName());
        buttons.setText(fightButton, fightText(dungeon));
        StringBuilder text = new StringBuilder();
        if (!isOpen(place)) {
            // Fermé : la description attendra, place à ce qu'il faut faire pour l'ouvrir.
            String previous = place.getPrevious().getName();
            String previousName = Character.toLowerCase(previous.charAt(0)) + previous.substring(1);
            text.append(hard ? Lang.f("Lieu fermé. Termine d'abord {0} en mode difficile.", previousName)
                : Lang.f("Lieu fermé. Termine d'abord {0}.", previousName));
            text.append('\n').append(Lang.f("Donjons vaincus là-bas : {0}/{1}",
                clearedCount(place.getPrevious()), place.getPrevious().getDungeons().size()));
        } else {
            text.append(dungeon.getDescription());
            if (profile.isCleared(dungeon, hard)) text.append('\n').append(Lang.t("Déjà vidé."));
        }
        // Pas de chiffres techniques (force du lieu, PV des ennemis) : le joueur n'en a pas besoin (Astra, 2026-11-23).
        text.append("\n\n").append(Lang.f("Combat {0} : {1}", 1, dungeon.getSoldier().getDisplayName()));
        text.append('\n').append(Lang.f("Combat {0} : {1}", 2, dungeon.getKing().getDisplayName()));
        int percent = profile.coinsPercent(place, hard);
        text.append("\n\n").append(Lang.f("Coffre : {0} pièces + 1 carte",
            Money.formatCoins(CoinRewards.share(place.getChestCoins(hard), percent))));
        if (percent < 100) { // un lieu en dessous de celui du rang joué rapporte moins (Astra, 2026-11-15)
            text.append('\n').append(Lang.f("Ton rang est au-dessus de ce lieu : tu n'y gagnes que {0} % des pièces.", percent));
        }
        for (Dungeon.Loot loot : dungeon.getLoot()) {
            text.append('\n').append(Lang.f("{0} {1} %", cardNames.get(loot.cardId()), loot.percent()));
        }
        text.append("\n\n").append(Lang.t("Clic droit ou R : détail des récompenses."));
        dungeonText.setText(text);
        for (Actor actor : List.of(dungeonName, dungeonText)) {
            actor.clearActions();
            actor.getColor().a = 0f;
            actor.addAction(Actions.fadeIn(0.25f, Interpolation.pow2Out));
        }
        layout();
    }

    /** @return le nombre de donjons de {@code p} dont le roi est battu, dans le mode choisi. */
    private int clearedCount(Place p) {
        return (int) p.getDungeons().stream().filter(dungeon -> profile.isCleared(dungeon, hard)).count();
    }

    /** @return {@code true} si le lieu {@code p} peut être joué dans le mode choisi. */
    private boolean isOpen(Place p) { return profile.isOpen(p, hard); }

    /** Fait défiler la liste jusqu'au lieu choisi, s'il est caché (au retour d'un combat dans un lieu du bas). */
    private void showSelectedRow() {
        MenuOption row = rows.get(place.ordinal());
        listScroll.scrollTo(row.getX(), row.getY() - ROW_GAP, row.getWidth(), row.getHeight() + ROW_GAP * 2f);
        listScroll.updateVisualScroll();
        placeListKnob();
    }

    /** Le curseur de la barre : sa taille suit la part visible de la liste, sa place le défilement. */
    private void placeListKnob() {
        if (listContent.getHeight() <= 0f) return;
        float railHeight = listRail.getHeight();
        float knobHeight = Math.max(30f, railHeight * listScroll.getHeight() / listContent.getHeight());
        float y = listRail.getY() + (railHeight - knobHeight) * (1f - listScroll.getVisualScrollPercentY());
        listKnob.setBounds(listRail.getX(), y, LIST_BAR, knobHeight);
    }

    /** Liste des lieux : un lieu fermé à peine visible, puis « 2/4 » ou la pastille d'un lieu vidé, dans le mode choisi. */
    private void refreshRows() {
        Place[] places = Place.values();
        for (int i = 0; i < places.length; i++) {
            Place rowPlace = places[i];
            rows.get(i).getColor().a = isOpen(rowPlace) ? 1f : LOCKED_ALPHA;
            int cleared = clearedCount(rowPlace);
            int total = rowPlace.getDungeons().size();
            rowCounts.get(i).setText(cleared + "/" + total);
            rowCounts.get(i).setVisible(isOpen(rowPlace) && cleared < total);
            rowBadges.get(i).setVisible(cleared == total);
        }
    }

    /** @return le texte du bouton du mode : celui qui est choisi. */
    private String modeText() { return hard ? Lang.t("Mode difficile") : Lang.t("Mode normal"); }

    /** Bascule entre le mode normal et l'Exploration difficile : le même lieu, dans l'autre mode. */
    private void toggleMode() {
        if (!profile.isExplorationHardOpen()) return;
        hard = !hard;
        buttons.setText(modeButton, modeText());
        refreshRows();
        int keep = selected;
        selectPlace(place);
        if (keep >= 0) selectDungeon(keep, false);
    }

    /** @return une image pixel art affichée sans lissage. */
    private static Image pixelImage(Texture texture) {
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return new Image(new TextureRegionDrawable(new TextureRegion(texture)));
    }

    /**
     * @return la pastille « vaincu » de l'entrée {@code gate} : posée sur son coin
     *         en haut à droite, elle la suit quand elle grandit ou flotte.
     */
    private Image badgeFor(Image gate) {
        Image badge = new Image(new TextureRegionDrawable(new TextureRegion(badgeTexture))) {
            @Override
            public void act(float delta) {
                super.act(delta);
                float scale = gate.getScaleX();
                float size = gate.getWidth() * BADGE_SHARE * scale;
                float right = gate.getX() + gate.getWidth() / 2f + gate.getWidth() * scale / 2f;
                float top = gate.getY() + gate.getHeight() * scale;
                setBounds(right - size * 0.85f, top - size * 0.85f, size, size);
            }
        };
        badge.setTouchable(Touchable.disabled);
        badge.act(0f);
        return badge;
    }

    /** L'entrée du donjon choisi flotte doucement (à relancer après chaque mise en page). */
    private void bobSelectedGate() {
        for (int i = 0; i < gates.size(); i++) {
            Image gate = gates.get(i);
            gate.clearActions();
            if (i == selected) {
                gate.addAction(Actions.forever(Actions.sequence(
                    Actions.moveBy(0f, 6f, 0.6f, Interpolation.sine), Actions.moveBy(0f, -6f, 0.6f, Interpolation.sine))));
            }
        }
    }

    /** Joue le deck enregistré suivant. */
    private void nextDeck() {
        profile.selectDeckSlot(profile.nextUsedDeckSlot(profile.getDeckSlot()));
        deckButton.setText(deckText());
    }

    /** @return le texte du bouton du deck joué (un clic passe au deck enregistré suivant). */
    private String deckText() {
        return Lang.f("Deck joué : {0}", profile.getDeckSlot() + 1);
    }

    /** Entre dans le donjon choisi : fondu au noir puis combat contre son soldat. */
    private void launch() {
        if (leaving || selected < 0 || !isOpen(place)) return;
        Dungeon dungeon = place.getDungeons().get(selected);
        // Le Joueur Masqué prend parfois la place du soldat ; en mode ADMIN, seulement si on le choisit.
        profile.setLastDungeon(dungeon, hard);
        if (!profile.isAdmin()) {
            goTo(() -> new GameScreen(luckyGame, newRun(profile, dungeon, hard)));
            return;
        }
        EnemyKind rival = fight == RIVAL_FIGHT ? Rival.of(place) : null;
        int start = fight == ADMIN_FIGHTS - 1 ? 1 : 0;
        boolean golden = fight == GOLDEN_FIGHT;
        goTo(() -> new GameScreen(luckyGame, (rival != null ? new DungeonRun(dungeon, 0, rival)
            : new DungeonRun(dungeon, start, golden)).hard(hard)));
    }

    /**
     * @return la descente du donjon {@code dungeon} hors mode ADMIN : le Joueur Masqué prend parfois la place
     *         du soldat (aussi pour le bouton « Continuer » du menu)
     */
    public static DungeonRun newRun(PlayerProfile profile, Dungeon dungeon, boolean hard) {
        EnemyKind rival = Rival.roll(Place.of(dungeon), profile::hasDefeated, new Random());
        return (rival != null ? new DungeonRun(dungeon, 0, rival) : new DungeonRun(dungeon, 0, false)).hard(hard);
    }

    /** Choix du mode ADMIN pour affronter le Joueur Masqué du lieu à la place du soldat (après le roi). */
    private static final int RIVAL_FIGHT = ADMIN_FIGHTS;

    /**
     * Mode ADMIN : passe du soldat au soldat doré, au roi du donjon choisi, au Joueur Masqué du lieu
     * (s'il en a un), puis de nouveau au soldat.
     */
    private void nextFight() {
        if (selected < 0) return;
        fight = (fight + 1) % (Rival.of(place) != null ? RIVAL_FIGHT + 1 : ADMIN_FIGHTS);
        buttons.setText(fightButton, fightText(place.getDungeons().get(selected)));
        layout();
    }

    /** @return le texte du bouton du combat choisi en mode ADMIN (ex : « Combat 2 : Roi de Pique »). */
    private String fightText(Dungeon dungeon) {
        if (fight == GOLDEN_FIGHT) return Lang.f("Combat 1 : {0} (version dorée)", dungeon.getSoldier().getDisplayName());
        if (fight == RIVAL_FIGHT) return Lang.f("Combat {0} : {1}", 1, Rival.of(place).getDisplayName());
        String name = (fight == 0 ? dungeon.getSoldier() : dungeon.getKing()).getDisplayName();
        return Lang.f("Combat {0} : {1}", fight == 0 ? 1 : 2, name);
    }

    /** Ouvre le détail des récompenses du donjon choisi. */
    private void showRewards() {
        if (leaving || selected < 0) return;
        rewards.show(place.getDungeons().get(selected), profile, hard);
        fade.toFront();
    }



    // -------------------------------------------------------------------------
    // Mise en page et cycle de vie
    // -------------------------------------------------------------------------

    /** Place le titre, les deux panneaux, la carte, ses entrées, les informations et les boutons. */
    @Override
    protected void layoutContent(float width, float height) {
        title.setPosition((width - title.getWidth()) / 2f, height - TITLE_TOP - title.getHeight() / 2f);

        float panelTop    = height - PANEL_TOP;
        float panelBottom = BOTTOM_SPACE;
        float panelHeight = panelTop - panelBottom;
        listPanel.setBounds(MARGIN, panelBottom, LIST_WIDTH, panelHeight);
        // La zone qui défile : à l'intérieur du bord du panneau en hauteur, plus large que lui
        // pour les jetons qui tournent de part et d'autre du lieu choisi.
        float scrollBottom = panelBottom + LIST_BORDER;
        float scrollHeight = panelHeight - LIST_BORDER * 2f;
        float scrollWidth  = MARGIN + LIST_WIDTH + MARGIN / 2f; // jusqu'au panneau du lieu
        float contentHeight = Math.max(scrollHeight,
            (PANEL_PAD - LIST_BORDER) * 2f + rows.size() * ROW_HEIGHT + (rows.size() - 1) * ROW_GAP);
        listScroll.setBounds(0f, scrollBottom, scrollWidth, scrollHeight);
        listContent.setSize(scrollWidth, contentHeight);
        float rowX = MARGIN + (LIST_WIDTH - ROW_WIDTH) / 2f;
        for (int i = 0; i < rows.size(); i++) {
            float rowY = contentHeight - (PANEL_PAD - LIST_BORDER) - ROW_HEIGHT - i * (ROW_HEIGHT + ROW_GAP);
            rows.get(i).setPosition(rowX, rowY);
            Label count = rowCounts.get(i);
            count.pack();
            count.setPosition(rowX + ROW_WIDTH - 14f - count.getWidth(), rowY + (ROW_HEIGHT - count.getHeight()) / 2f);
            rowBadges.get(i).setBounds(rowX + ROW_WIDTH - 10f - ROW_BADGE, rowY + (ROW_HEIGHT - ROW_BADGE) / 2f,
                ROW_BADGE, ROW_BADGE);
        }
        listScroll.layout();
        boolean overflows = contentHeight > scrollHeight + 0.5f;
        listRail.setBounds(MARGIN + LIST_WIDTH - LIST_BORDER - LIST_BAR, scrollBottom, LIST_BAR, scrollHeight);
        listRail.setVisible(overflows);
        listKnob.setVisible(overflows);
        showSelectedRow();

        float detailX     = MARGIN + LIST_WIDTH + MARGIN / 2f;
        float detailWidth = width - detailX - MARGIN;
        detailPanel.setBounds(detailX, panelBottom, detailWidth, panelHeight);
        float innerX     = detailX + PANEL_PAD;
        float innerWidth = detailWidth - PANEL_PAD * 2;

        placeLabel.pack();
        placeLabel.setPosition(innerX, panelTop - PANEL_PAD - placeLabel.getHeight());

        // La carte, à la plus grande taille entière qui laisse la place à la colonne du donjon.
        float mapTop       = placeLabel.getY() - 20f;
        float maxMapWidth  = innerWidth - INFO_WIDTH - PANEL_PAD;
        float maxMapHeight = mapTop - panelBottom - PANEL_PAD;
        // La règle du lieu, sous la carte : on lui garde sa place avant de choisir la taille de la carte.
        float ruleHeight = 0f;
        if (ruleName.isVisible()) {
            ruleName.pack();
            ruleText.setWidth(maxMapWidth);
            ruleText.pack();
            ruleText.setWidth(maxMapWidth);
            ruleHeight = RULE_GAP + ruleName.getHeight() + 4f + ruleText.getHeight();
            maxMapHeight -= ruleHeight;
        }
        mapScale = 1f;
        while ((mapScale + 1) * ExplorationArt.MAP_WIDTH <= maxMapWidth
            && (mapScale + 1) * ExplorationArt.MAP_HEIGHT <= maxMapHeight) {
            mapScale += 1f;
        }
        float mapWidth  = ExplorationArt.MAP_WIDTH * mapScale;
        float mapHeight = ExplorationArt.MAP_HEIGHT * mapScale;
        float mapX = innerX, mapY = mapTop - mapHeight;
        map.setBounds(mapX, mapY, mapWidth, mapHeight);
        mapLife.setBounds(mapX, mapY, mapWidth, mapHeight);
        float frame = 10f;
        mapFrame.setBounds(mapX - frame, mapY - frame, mapWidth + frame * 2, mapHeight + frame * 2);
        if (ruleName.isVisible()) {
            ruleText.setWidth(mapWidth);
            ruleText.pack();
            ruleText.setWidth(mapWidth);
            ruleName.setPosition(mapX, mapY - RULE_GAP - ruleName.getHeight());
            ruleText.setPosition(mapX, ruleName.getY() - 4f - ruleText.getHeight());
        }

        // Entrées des donjons : le bas de chaque entrée au bout de son chemin.
        float gateSize = ExplorationArt.GATE_SIZE * mapScale * 0.75f;
        for (int i = 0; i < gates.size(); i++) {
            int[][] spots = ExplorationArt.gates(place);
            int[] spot = spots[i % spots.length];
            float centerX = mapX + spot[0] * mapScale;
            float bottomY = mapY + (ExplorationArt.MAP_HEIGHT - spot[1] - 7) * mapScale;
            Image gate = gates.get(i);
            gate.setBounds(centerX - gateSize / 2f, bottomY, gateSize, gateSize);
            gate.setOrigin(Align.bottom);
            Label label = gateLabels.get(i);
            label.pack();
            label.setPosition(centerX - label.getWidth() / 2f, bottomY - label.getHeight());
        }

        float infoX = mapX + mapWidth + PANEL_PAD;
        float infoWidth = detailX + detailWidth - PANEL_PAD - infoX;
        dungeonName.setWidth(infoWidth);
        dungeonName.pack();
        dungeonName.setWidth(infoWidth);
        // La cagnotte du lieu : sur la ligne de son nom, contre le bord droit du panneau.
        // Si le nom est trop long, elle passe en haut de la colonne du donjon.
        potText.pack();
        float potIconWidth = POT_ICON_HEIGHT * hud.iconPot.getWidth() / hud.iconPot.getHeight();
        float potRight = detailX + detailWidth - PANEL_PAD;
        float potLeft = potRight - potText.getWidth() - POT_ICON_GAP - potIconWidth;
        float infoTop = mapTop;
        float potCenter;
        if (potLeft >= placeLabel.getX() + placeLabel.getWidth() + PANEL_PAD) {
            potCenter = placeLabel.getY() + placeLabel.getHeight() / 2f;
        } else {
            potRight = infoX + potText.getWidth() + POT_ICON_GAP + potIconWidth;
            potCenter = mapTop - POT_ICON_HEIGHT / 2f;
            if (potText.isVisible()) infoTop = mapTop - POT_ICON_HEIGHT - 12f;
        }
        potText.setPosition(potRight - potText.getWidth(), potCenter - potText.getHeight() / 2f);
        potIcon.setBounds(potText.getX() - POT_ICON_GAP - potIconWidth, potCenter - POT_ICON_HEIGHT / 2f,
            potIconWidth, POT_ICON_HEIGHT);
        dungeonName.setPosition(infoX, infoTop - dungeonName.getHeight());
        dungeonText.setWidth(infoWidth);
        float textTop = dungeonName.getY() - 12f;
        dungeonText.setHeight(Math.max(60f, textTop - panelBottom - PANEL_PAD));
        dungeonText.setPosition(infoX, panelBottom + PANEL_PAD);

        enterButton.setPosition(detailX + detailWidth - enterButton.getWidth(), (BOTTOM_SPACE - enterButton.getHeight()) / 2f);
        deckButton.setPosition(enterButton.getX() - 24f - deckButton.getWidth(), enterButton.getY());
        backButton.setPosition(MARGIN, (BOTTOM_SPACE - backButton.getHeight()) / 2f);
        tutorialButton.setPosition(backButton.getX() + backButton.getWidth() + 20f, backButton.getY());
        modeButton.setPosition(tutorialButton.getX() + tutorialButton.getWidth() + 20f, backButton.getY());
        fightButton.setPosition(enterButton.getX() - 24f - fightButton.getWidth(), enterButton.getY());
        float rewardsRight = deckButton.isVisible() ? deckButton.getX()
            : fightButton.isVisible() ? fightButton.getX() : enterButton.getX();
        rewardsButton.setPosition(rewardsRight - 24f - rewardsButton.getWidth(), enterButton.getY());
        if (rewards.isShown()) rewards.layout();
        bobSelectedGate(); // les entrées viennent d'être replacées
    }

    /**
     * Gauche/droite pour choisir un donjon, Entrée ou Espace pour y entrer, R pour
     * ses récompenses, F (mode ADMIN) pour choisir le combat, Échap pour revenir au menu principal.
     */
    @Override
    protected boolean onKey(int keycode) {
        if (rewards.isShown()) { // le détail des récompenses ouvert : Échap (ou Entrée) le referme
            if (keycode != Input.Keys.ESCAPE && keycode != Input.Keys.ENTER && keycode != Input.Keys.R) {
                return !KeyboardNavigation.isNavigationKey(keycode); // le clavier peut parcourir le détail
            }
            clickSound.play();
            rewards.hide();
            return true;
        }
        int count = place.getDungeons().size();
        switch (keycode) {
            case Input.Keys.LEFT, Input.Keys.A, Input.Keys.UP, Input.Keys.W ->
                selectDungeon((selected + count - 1) % count, true);
            case Input.Keys.RIGHT, Input.Keys.D, Input.Keys.DOWN, Input.Keys.S ->
                selectDungeon((selected + 1) % count, true);
            case Input.Keys.ENTER, Input.Keys.SPACE -> {
                clickSound.play();
                launch();
            }
            case Input.Keys.ESCAPE -> {
                clickSound.play();
                onBack();
            }
            case Input.Keys.R -> {
                clickSound.play();
                showRewards();
            }
            case Input.Keys.M, Input.Keys.SEMICOLON -> { // la touche M d'un AZERTY arrive comme le point-virgule
                if (!modeButton.isVisible()) return false;
                clickSound.play();
                toggleMode();
            }
            case Input.Keys.F -> {
                if (!fightButton.isVisible()) return false;
                clickSound.play();
                nextFight();
            }
            default -> { return false; }
        }
        return true;
    }

    @Override
    public void dispose() {
        super.dispose();
        firstVisit.dispose();
        chipTexture.dispose();
        badgeTexture.dispose();
        Fonts.release(rowFont);
        Fonts.release(placeFont);
        Fonts.release(nameFont);
        Fonts.release(bodyFont);
        Fonts.release(gateFont);
        Fonts.release(ruleFont);
        Fonts.release(ruleBody);
        rewards.dispose();
    }

    /** Bouton « Tutoriel » : le Croupier présente l'écran de nouveau. */
    private void replayGuide() {
        firstVisit.replay();
        fade.toFront();
    }
}
