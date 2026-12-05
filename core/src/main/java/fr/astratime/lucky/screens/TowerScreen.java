package fr.astratime.lucky.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import fr.astratime.lucky.LuckyGame;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.progress.LastPlay;
import fr.astratime.lucky.progress.PlayerProfile;
import fr.astratime.lucky.assets.EnemyTextures;
import fr.astratime.lucky.assets.Fonts;
import fr.astratime.lucky.assets.Palette;
import fr.astratime.lucky.entities.enemy.EnemyKind;
import fr.astratime.lucky.entities.tower.Chapter;
import fr.astratime.lucky.entities.tower.CroupierRun;
import fr.astratime.lucky.entities.tower.EndlessRewards;
import fr.astratime.lucky.entities.tower.EndlessRun;
import fr.astratime.lucky.entities.tower.TowerRun;
import fr.astratime.lucky.views.MenuOption;

import java.util.ArrayList;
import java.util.List;

/**
 * Tour des épreuves : choix du chapitre, devant le décor du casino assombri.
 *
 * À gauche, un panneau liste les chapitres ; à droite, le chapitre sélectionné
 * (survol de la souris ou flèches) montre son titre, son illustration et son
 * récit. Un clic sur un chapitre ouvert (ou Entrée, ou « Commencer ») le lance :
 * trois combats à la suite (voir {@link TowerRun}, {@link GameScreen}). Un
 * chapitre s'ouvre quand le précédent est terminé, dans le même mode ; les
 * autres sont grisés. Sous les chapitres, une fois le mode difficile ouvert, le
 * mode sans fin ({@link EndlessRun}) : ouvert après le dernier chapitre difficile. Échap
 * ou « Retour » ramène au menu principal.
 */
public class TowerScreen extends CasinoMenuScreen {

    private static final String CHIP_PATH   = "menu/chip_spin.png";

    private static final float TITLE_TOP    = 110f;    // du haut de l'écran au centre du titre
    private static final float LIST_WIDTH   = 420f;
    private static final float ROW_WIDTH    = 340f;
    private static final float ROW_HEIGHT   = 76f;
    /** Hauteur des lignes quand la liste en a plus de {@link #ROOMY_ROWS} (10 chapitres, sans fin, Croupier). */
    private static final float SMALL_ROW_HEIGHT = 50f;
    private static final int   ROOMY_ROWS   = 8;
    private static final float ROW_GAP      = 18f;
    private static final float PANEL_PAD    = 40f;
    private static final float PANEL_TOP    = 210f;    // du haut de l'écran au haut des panneaux
    private static final float BOTTOM_SPACE = 130f;    // sous les panneaux : boutons
    private static final float ART_SCALE    = 4f;      // pixels de l'illustration
    private static final Color LOCKED_TEXT  = new Color(0.55f, 0.52f, 0.48f, 1f);

    /** Première visite : le Croupier présente l'écran. */
    private final FirstVisitGuide firstVisit;
    private final EnemyTextures   enemyTextures;
    private final Texture         chipTexture = new Texture(Gdx.files.internal(CHIP_PATH));
    private final BitmapFont      rowFont;
    /** Hauteur des lignes de la liste : plus basses quand il y en a beaucoup, pour tenir dans le panneau. */
    private final float           rowHeight;
    private final BitmapFont      labelFont   = Fonts.jersey(36, Palette.CREAM, 3f, Palette.TEXT_SHADE);
    private final BitmapFont      chapterFont = Fonts.jersey(72, Palette.GOLD, 5f, Palette.TEXT_SHADE);
    private final BitmapFont      bodyFont    = Fonts.jersey(36, Color.WHITE, 2f, Palette.TEXT_SHADE);
    private final BitmapFont      lockFont    = Fonts.jersey(160, LOCKED_TEXT, 6f, Palette.TEXT_SHADE);

    private final Image             listPanel;
    private final Image             detailPanel;
    private final List<MenuOption>  rows = new ArrayList<>();
    private final Label             chapterLabel;
    private final Label             chapterTitle;
    private final Image             art;
    private final Image             artFrame;
    private final Label             lockMark;
    private final Label             description;
    private final TextButton        startButton;
    private final TextButton        modeButton;
    /** Mode ADMIN : choix du combat où l'ascension commence (premier ennemi, un challenger ou le boss). */
    private final TextButton        fightButton;
    private final TextButton        backButton;
    /** Rejoue la présentation du Croupier. */
    private final TextButton        tutorialButton;

    private int     selected = -1;
    /** Mode difficile choisi (ouvert une fois la Machine Originelle battue). */
    private boolean hard;
    /** Mode ADMIN : combat choisi, index dans {@link TowerRun#fights(Chapter)} (0 : le premier ennemi). */
    private int     fight;
    /** Mode sans fin : palier d'où part la montée (0 : l'étage 1), le plus haut atteint par défaut. */
    private int     endlessCheckpoint;

    public TowerScreen(LuckyGame luckyGame) {
        this(luckyGame, Chapter.values()[0], false);
    }

    /**
     * Écran des chapitres ouvert sur {@code chapter} dans le mode {@code hardMode} :
     * au retour d'un combat, le chapitre qui vient d'être joué.
     */
    public TowerScreen(LuckyGame luckyGame, Chapter chapter, boolean hardMode) {
        this(luckyGame, chapter.ordinal(), hardMode);
    }

    /** @return l'écran des chapitres ouvert sur le mode sans fin (au retour d'un de ses combats). */
    public static TowerScreen onEndless(LuckyGame luckyGame) {
        return new TowerScreen(luckyGame, ENDLESS_ROW, true);
    }

    /** @return l'écran des chapitres ouvert sur le Croupier (au retour de son combat). */
    public static TowerScreen onCroupier(LuckyGame luckyGame) {
        return new TowerScreen(luckyGame, CROUPIER_ROW, true);
    }

    /** Ligne du mode sans fin dans la liste, sous les chapitres. */
    private static final int ENDLESS_ROW = Chapter.values().length;
    /** Ligne du Croupier, boss secret, sous le mode sans fin : elle n'apparaît qu'une fois ouverte. */
    private static final int CROUPIER_ROW = ENDLESS_ROW + 1;

    private TowerScreen(LuckyGame luckyGame, int startRow, boolean hardMode) {
        super(luckyGame, Lang.t("HISTOIRE"), 96, VEIL_ALPHA);
        this.hard      = hardMode && luckyGame.getProfile().isTowerHardOpen();
        this.enemyTextures = assets.enemyTextures();

        listPanel   = new Image(hud.panelDrawable());
        detailPanel = new Image(hud.panelDrawable());
        listPanel.setTouchable(Touchable.disabled);
        detailPanel.setTouchable(Touchable.disabled);

        int rowCount = Chapter.values().length + (luckyGame.getProfile().isTowerHardOpen() ? 1 : 0)
            + (luckyGame.getProfile().isTowerHardOpen() && luckyGame.getProfile().isCroupierOpen() ? 1 : 0);
        boolean roomy = rowCount <= ROOMY_ROWS;
        rowHeight = roomy ? ROW_HEIGHT : SMALL_ROW_HEIGHT;
        rowFont   = roomy ? Fonts.jersey(50, Color.WHITE, 4f, Palette.TEXT_SHADE)
                          : Fonts.jersey(38, Color.WHITE, 3f, Palette.TEXT_SHADE);
        Label.LabelStyle rowStyle = new Label.LabelStyle(rowFont, Color.WHITE);
        Chapter[] chapters = Chapter.values();
        for (int i = 0; i < chapters.length; i++) {
            int index = i;
            MenuOption row = new MenuOption(chapters[i].getLabel(), rowStyle, hud.insetDrawable(),
                new TextureRegion(chipTexture), ROW_WIDTH, rowHeight);
            row.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1) select(index, true);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) {
                    select(index, false);
                    launch();
                }
            });
            rows.add(row);
        }
        // Le mode sans fin, sous les chapitres : la ligne n'apparaît qu'avec le mode difficile.
        if (luckyGame.getProfile().isTowerHardOpen()) {
            MenuOption row = new MenuOption(Lang.t("Sans fin"), rowStyle, hud.insetDrawable(),
                new TextureRegion(chipTexture), ROW_WIDTH, rowHeight);
            row.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1) select(ENDLESS_ROW, true);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) {
                    select(ENDLESS_ROW, false);
                    launch();
                }
            });
            rows.add(row);
        }
        // Le Croupier, boss secret : sa ligne n'apparaît qu'une fois le Désert vidé et le chapitre 6 difficile fini.
        if (rows.size() == CROUPIER_ROW && luckyGame.getProfile().isCroupierOpen()) {
            MenuOption row = new MenuOption(Lang.t("Le Croupier"), rowStyle, hud.insetDrawable(),
                new TextureRegion(chipTexture), ROW_WIDTH, rowHeight);
            row.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1) select(CROUPIER_ROW, true);
                }

                @Override
                public void clicked(InputEvent event, float x, float y) {
                    select(CROUPIER_ROW, false);
                    launch();
                }
            });
            rows.add(row);
        }

        chapterLabel = new Label("", new Label.LabelStyle(labelFont, Color.WHITE));
        chapterTitle = new Label("", new Label.LabelStyle(chapterFont, Color.WHITE));
        artFrame     = new Image(hud.insetDrawable());
        art          = new Image(new TextureRegionDrawable(new TextureRegion(enemyTextures.chapterArt(Chapter.GENESE))));
        lockMark     = new Label("?", new Label.LabelStyle(lockFont, Color.WHITE));
        lockMark.setAlignment(Align.center);
        description  = new Label("", new Label.LabelStyle(bodyFont, Color.WHITE));
        description.setWrap(true);
        description.setAlignment(Align.topLeft);
        startButton  = buttons.createAction(Lang.t("Commencer"), clickSound, this::launch);
        backButton   = buttons.create(Lang.t("Retour"), clickSound, this::onBack);
        tutorialButton = buttons.create(Lang.t("Tutoriel"), clickSound, this::replayGuide);
        // Mode difficile : ouvert après la Machine Originelle ; le bouton bascule entre les deux modes.
        modeButton   = buttons.create(Lang.t("Mode difficile"), clickSound, this::toggleMode);
        modeButton.setText(hard ? Lang.t("Mode difficile") : Lang.t("Mode normal"));
        modeButton.setVisible(luckyGame.getProfile().isTowerHardOpen());
        endlessCheckpoint = luckyGame.getProfile().isAdmin() ? 0 : maxEndlessCheckpoint();
        fightButton  = buttons.create("", clickSound, this::nextFight);
        fightButton.setVisible(luckyGame.getProfile().isAdmin());

        stage.addActor(listPanel);
        stage.addActor(detailPanel);
        rows.forEach(stage::addActor);
        stage.addActor(chapterLabel);
        stage.addActor(chapterTitle);
        stage.addActor(artFrame);
        stage.addActor(art);
        stage.addActor(lockMark);
        stage.addActor(description);
        stage.addActor(startButton);
        stage.addActor(modeButton);
        stage.addActor(fightButton);
        stage.addActor(backButton);
        stage.addActor(tutorialButton);
        reveal();

        select(Math.min(startRow, rows.size() - 1), false);
        layout();
        firstVisit = new FirstVisitGuide(stage, hud, clickSound, luckyGame.getProfile(), PlayerProfile.GUIDE_TOWER,
            Lang.t("Le mode Histoire. Dix chapitres, de plus en plus durs."),
            Lang.t("Un chapitre : un premier combat, puis tu choisis ton adversaire parmi trois cartes, puis le "
                + "boss. Tes PV et tes gains te suivent."),
            Lang.t("Bats le boss pour ouvrir le chapitre suivant. L'Histoire ne rapporte pas de pièces."),
            Lang.t("Quitte un chapitre en route, et il faudra le recommencer depuis le début."),
            Lang.t("Finis l'Histoire : elle recommence en mode difficile. Plus loin encore, le mode sans fin."));
        fade.toFront();
    }

    // -------------------------------------------------------------------------
    // Sélection et lancement
    // -------------------------------------------------------------------------

    /** Sélectionne le chapitre {@code index} et montre son titre, son illustration et son récit. */
    private void select(int index, boolean sound) {
        if (index == selected) return;
        if (sound) hoverSound.play();
        selected = index;
        showChapter();
    }

    /** Montre le chapitre sélectionné : titre, illustration et récit (avec la règle du mode difficile). */
    private void showChapter() {
        int index = selected;
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setSelected(i == index);
            rows.get(i).setColor(isRowOpen(i) ? Color.WHITE : LOCKED_TEXT);
        }
        boolean endless = index == ENDLESS_ROW, croupier = index == CROUPIER_ROW;
        // le mode sans fin et le Croupier n'ont qu'un mode
        modeButton.setVisible(luckyGame.getProfile().isTowerHardOpen() && !croupier
            && (!endless || maxEndlessCheckpoint() > 0 && luckyGame.getProfile().isEndlessOpen()));
        buttons.setText(modeButton, endless ? Lang.f("Départ : étage {0}", EndlessRun.startAfter(endlessCheckpoint))
            : hard ? Lang.t("Mode difficile") : Lang.t("Mode normal"));
        fightButton.setVisible(luckyGame.getProfile().isAdmin() && !endless && !croupier);
        if (endless) {
            showEndless();
            return;
        }
        if (croupier) {
            showCroupier();
            return;
        }
        Chapter chapter = Chapter.values()[index];
        boolean open = isOpen(chapter);
        chapterLabel.setText(hard ? Lang.f("{0} · DIFFICILE", chapter.getLabel().toUpperCase())
            : chapter.getLabel().toUpperCase());
        chapterTitle.setText(chapter.getTitle());
        description.setText(!open
            ? Lang.f(hard ? "Termine le {0} en mode difficile pour ouvrir ce chapitre."
                    : "Termine le {0} pour ouvrir ce chapitre.",
                chapter.getPrevious().getLabel().toLowerCase())
            : chapter.getDescription()); // pas de chiffres techniques (force, PV) : le joueur n'en a pas besoin
        ((TextureRegionDrawable) art.getDrawable()).setRegion(new TextureRegion(enemyTextures.chapterArt(chapter)));
        art.setVisible(open);
        lockMark.setVisible(!open);
        buttons.setText(fightButton, fightText(chapter));
        showStart(open);
    }

    /** Montre le mode sans fin : ses règles, la force de son premier étage et le record. */
    private void showEndless() {
        boolean open = luckyGame.getProfile().isEndlessOpen();
        int best = luckyGame.getProfile().getEndlessBest();
        chapterLabel.setText(best > 0 ? Lang.f("MODE SANS FIN · RECORD : ÉTAGE {0}", best) : Lang.t("MODE SANS FIN"));
        chapterTitle.setText(Lang.t("L'Ascension sans fin"));
        description.setText(!open
            ? Lang.f("Termine le chapitre {0} en mode difficile pour ouvrir le mode sans fin.", Chapter.last().getNumber())
            : Lang.f("Un boss tous les {0} étages, chaque étage plus fort. PV et gains gardés, aucune pièce. Chaque boss "
                    + "battu est un palier : tu peux repartir juste après, et le premier passage donne une carte ou un "
                    + "rouleau introuvables ailleurs.", EndlessRun.BOSS_EVERY) + nextEndlessReward());
        ((TextureRegionDrawable) art.getDrawable()).setRegion(new TextureRegion(enemyTextures.chapterArt(Chapter.last())));
        art.setVisible(open);
        lockMark.setVisible(!open);
        showStart(open);
    }

    /** @return la ligne de la prochaine récompense du mode sans fin (vide s'il n'y en a plus). */
    private String nextEndlessReward() {
        EndlessRewards.Reward next = EndlessRewards.next(luckyGame.getProfile().isAdmin() ? 0
            : luckyGame.getProfile().getEndlessBest());
        if (next == null) return "";
        return "\n" + (next.isReel()
            ? Lang.f("Prochaine récompense, étage {0} : le rouleau {1}.", next.floor(), next.displayName())
            : Lang.f("Prochaine récompense, étage {0} : la carte {1}.", next.floor(), next.displayName()));
    }

    /**
     * @return le plus haut palier d'où une montée peut partir : celui du record (en mode ADMIN, le dernier palier
     *         qui a une récompense, pour tout essayer)
     */
    private int maxEndlessCheckpoint() {
        if (luckyGame.getProfile().isAdmin()) return EndlessRewards.all().get(EndlessRewards.all().size() - 1).floor();
        return luckyGame.getProfile().getEndlessCheckpoint();
    }

    /** Montre le Croupier, boss secret : son portrait et son défi. */
    private void showCroupier() {
        boolean beaten = luckyGame.getProfile().hasDefeated(EnemyKind.GRAND_CROUPIER) && !luckyGame.getProfile().isAdmin();
        chapterLabel.setText(beaten ? Lang.t("BOSS SECRET · VAINCU") : Lang.t("BOSS SECRET"));
        chapterTitle.setText(Lang.t("Le Croupier"));
        description.setText(Lang.t("Il t'a tout appris. Il tient toutes les machines. Ce soir, il s'assoit en face de toi, "
                + "avec ton propre deck.\n\nUn seul combat en trois phases. À chaque tour, il saisit "
                + "ton plus gros bonus. Blessé, il truque ta table. Presque vaincu, il joue cartes sur table. Aucune pièce."));
        ((TextureRegionDrawable) art.getDrawable()).setRegion(new TextureRegion(artTexture()));
        art.setVisible(true);
        lockMark.setVisible(false);
        showStart(true);
    }

    /** @return l'illustration de la ligne choisie : son chapitre, le sommet de la Tour, ou le Croupier. */
    private Texture artTexture() {
        if (selected == CROUPIER_ROW) return enemyTextures.portrait(EnemyKind.GRAND_CROUPIER);
        return enemyTextures.chapterArt(selected == ENDLESS_ROW ? Chapter.last() : Chapter.values()[Math.max(0, selected)]);
    }

    /** Bouton « Commencer » (ou « Verrouillé »), puis le panneau de droite en fondu. */
    private void showStart(boolean open) {
        startButton.setDisabled(!open);
        startButton.setText(open ? Lang.t("Commencer") : Lang.t("Verrouillé"));
        // Le panneau de droite apparaît en fondu à chaque changement.
        for (Actor actor : List.of(chapterLabel, chapterTitle, art, lockMark, description)) {
            actor.clearActions();
            actor.getColor().a = 0f;
            actor.addAction(Actions.fadeIn(0.25f, Interpolation.pow2Out));
        }
        layout();
    }

    /** @return {@code true} si la ligne {@code index} peut être jouée (chapitre ouvert, ou mode sans fin ouvert). */
    private boolean isRowOpen(int index) {
        if (index == CROUPIER_ROW) return luckyGame.getProfile().isCroupierOpen();
        return index == ENDLESS_ROW ? luckyGame.getProfile().isEndlessOpen() : isOpen(Chapter.values()[index]);
    }

    /** Lance le chapitre sélectionné, s'il est ouvert : fondu au noir puis premier combat. */
    private void launch() {
        if (leaving || !isRowOpen(selected)) return;
        if (selected == ENDLESS_ROW) {
            int start = EndlessRun.startAfter(endlessCheckpoint);
            luckyGame.getProfile().setLastPlay(LastPlay.endless());
            goTo(() -> new GameScreen(luckyGame, new EndlessRun(start)));
            return;
        }
        if (selected == CROUPIER_ROW) {
            luckyGame.getProfile().setLastPlay(LastPlay.croupier());
            goTo(() -> new GameScreen(luckyGame, new CroupierRun()));
            return;
        }
        Chapter chapter = Chapter.values()[selected];
        if (!isOpen(chapter)) return;
        boolean admin = luckyGame.getProfile().isAdmin() && fight > 0;
        int chosen = fight;
        luckyGame.getProfile().setLastPlay(LastPlay.story(chapter, hard));
        goTo(() -> new GameScreen(luckyGame,
            admin ? TowerRun.startingAt(chapter, hard, chosen) : newRun(luckyGame.getProfile(), chapter, hard)));
    }

    /** @return le chapitre {@code chapter} hors mode ADMIN (aussi pour le bouton « Continuer » du menu). */
    public static TowerRun newRun(PlayerProfile profile, Chapter chapter, boolean hard) {
        return new TowerRun(chapter, hard).withRival(!profile.hasDefeated(EnemyKind.RIVAL_HISTOIRE));
    }

    /** Mode ADMIN : passe au combat suivant du chapitre (après le boss, revient au premier). */
    private void nextFight() {
        fight = (fight + 1) % TowerRun.fights(Chapter.values()[selected]).size();
        buttons.setText(fightButton, fightText(Chapter.values()[selected]));
        layout();
    }

    /** @return le texte du bouton du combat choisi en mode ADMIN (ex : « Combat 2 : Tricheur »). */
    private String fightText(Chapter chapter) {
        EnemyKind kind = TowerRun.fights(chapter).get(fight);
        return Lang.f("Combat {0} : {1}", TowerRun.stageNumber(chapter, fight), kind.getDisplayName());
    }

    /** @return {@code true} si {@code chapter} peut être joué dans le mode choisi (le précédent est terminé). */
    private boolean isOpen(Chapter chapter) {
        return luckyGame.getProfile().isOpen(chapter, hard);
    }

    /** Bascule entre le mode normal et le mode difficile. */
    private void toggleMode() {
        if (selected == ENDLESS_ROW) { // mode sans fin : le palier de départ suivant (du plus haut, puis de l'étage 1)
            endlessCheckpoint = endlessCheckpoint <= 0 ? maxEndlessCheckpoint() : endlessCheckpoint - EndlessRun.BOSS_EVERY;
            showChapter();
            return;
        }
        hard = !hard;
        modeButton.setText(hard ? Lang.t("Mode difficile") : Lang.t("Mode normal"));
        showChapter();
    }

    // -------------------------------------------------------------------------
    // Mise en page et cycle de vie
    // -------------------------------------------------------------------------

    /** Place le titre, les deux panneaux, leur contenu et les boutons selon la taille de l'écran. */
    @Override
    protected void layoutContent(float width, float height) {
        title.setPosition((width - title.getWidth()) / 2f, height - TITLE_TOP - title.getHeight() / 2f);

        float panelTop    = height - PANEL_TOP;
        float panelBottom = BOTTOM_SPACE;
        float panelHeight = panelTop - panelBottom;
        listPanel.setBounds(MARGIN, panelBottom, LIST_WIDTH, panelHeight);
        float rowX = MARGIN + (LIST_WIDTH - ROW_WIDTH) / 2f;
        // Les lignes se resserrent un peu quand le Croupier s'ajoute, pour tenir dans le panneau.
        float step = Math.max(rowHeight + 4f, Math.min(rowHeight + ROW_GAP, (panelHeight - 2f * PANEL_PAD) / rows.size()));
        for (int i = 0; i < rows.size(); i++) {
            MenuOption row = rows.get(i);
            row.setPosition(rowX, panelTop - PANEL_PAD - rowHeight - i * step);
        }

        float detailX     = MARGIN + LIST_WIDTH + MARGIN / 2f;
        float detailWidth = width - detailX - MARGIN;
        detailPanel.setBounds(detailX, panelBottom, detailWidth, panelHeight);
        float innerX     = detailX + PANEL_PAD;
        float innerWidth = detailWidth - PANEL_PAD * 2;

        chapterLabel.pack();
        chapterLabel.setPosition(innerX, panelTop - PANEL_PAD - chapterLabel.getHeight());
        chapterTitle.pack();
        chapterTitle.setPosition(innerX, chapterLabel.getY() - chapterTitle.getHeight());

        // Illustration centrée, à la plus grande taille qui laisse la place au récit.
        float artScale = ART_SCALE;
        float artTop   = chapterTitle.getY() - 16f;
        float maxArtHeight = artTop - panelBottom - PANEL_PAD - 200f;
        Texture texture = artTexture();
        while (artScale > 1f && (texture.getHeight() * artScale > maxArtHeight || texture.getWidth() * artScale > innerWidth)) {
            artScale -= 1f;
        }
        float artWidth = texture.getWidth() * artScale, artHeight = texture.getHeight() * artScale;
        float artX = innerX + (innerWidth - artWidth) / 2f, artY = artTop - artHeight;
        art.setBounds(artX, artY, artWidth, artHeight);
        float frame = 10f;
        artFrame.setBounds(artX - frame, artY - frame, artWidth + frame * 2, artHeight + frame * 2);
        lockMark.setBounds(artX, artY, artWidth, artHeight);

        float descriptionTop = artY - frame - 24f;
        description.setWidth(innerWidth);
        description.setHeight(Math.max(60f, descriptionTop - panelBottom - PANEL_PAD));
        description.setPosition(innerX, panelBottom + PANEL_PAD);

        startButton.setPosition(detailX + detailWidth - startButton.getWidth(), (BOTTOM_SPACE - startButton.getHeight()) / 2f);
        modeButton.setPosition(startButton.getX() - modeButton.getWidth() - 20f, startButton.getY());
        float fightRight = modeButton.isVisible() ? modeButton.getX() : startButton.getX();
        fightButton.setPosition(fightRight - fightButton.getWidth() - 20f, startButton.getY());
        backButton.setPosition(MARGIN, (BOTTOM_SPACE - backButton.getHeight()) / 2f);
        tutorialButton.setPosition(backButton.getX() + backButton.getWidth() + 20f, backButton.getY());
    }

    /**
     * Haut/bas pour choisir un chapitre, Entrée ou Espace pour le lancer, F (mode
     * ADMIN) pour choisir le combat, Échap pour revenir au menu principal.
     */
    @Override
    protected boolean onKey(int keycode) {
        switch (keycode) {
            case Input.Keys.UP, Input.Keys.W -> select((selected + rows.size() - 1) % rows.size(), true);
            case Input.Keys.DOWN, Input.Keys.S -> select((selected + 1) % rows.size(), true);
            case Input.Keys.ENTER, Input.Keys.SPACE -> {
                if (isRowOpen(selected)) {
                    clickSound.play();
                    launch();
                }
            }
            case Input.Keys.F -> {
                if (!fightButton.isVisible()) return false;
                clickSound.play();
                nextFight();
            }
            case Input.Keys.ESCAPE -> {
                clickSound.play();
                onBack();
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
        Fonts.release(rowFont);
        Fonts.release(labelFont);
        Fonts.release(chapterFont);
        Fonts.release(bodyFont);
        Fonts.release(lockFont);
    }

    /** Bouton « Tutoriel » : le Croupier présente l'écran de nouveau. */
    private void replayGuide() {
        firstVisit.replay();
        fade.toFront();
    }
}
