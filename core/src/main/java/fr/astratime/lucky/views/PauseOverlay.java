package fr.astratime.lucky.views;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Disposable;
import fr.astratime.lucky.input.KeyboardNavigation;
import fr.astratime.lucky.LuckyGame;
import fr.astratime.lucky.assets.HudTextures;
import fr.astratime.lucky.assets.Palette;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.settings.AudioSettings;
import fr.astratime.lucky.settings.DisplaySettings;
import fr.astratime.lucky.settings.VisualSettings;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu pause, ouvert par Échap ou le bouton pause pendant un combat : un voile
 * assombrit le jeu (figé tant que le menu est ouvert) et un panneau propose de
 * reprendre la partie, de régler les options (les mêmes que celles du menu
 * principal), de recommencer le combat, de revenir à l'écran du mode joué
 * (Exploration ou Tour des épreuves, seulement dans ce mode) ou de revenir au
 * menu principal. On ne
 * quitte pas le jeu depuis un combat : seulement depuis le menu principal.
 *
 * Il a son propre Stage, dessiné par-dessus celui du jeu : tant qu'il est
 * ouvert, il reçoit seul les clics et le clavier ({@link #getInput()}).
 * Échap ferme le menu, ou revient de la page des options à la page pause.
 */
public class PauseOverlay implements Disposable {

    /** Taille minimale du menu : dans une fenêtre plus petite, il est réduit. */
    private static final float MIN_WIDTH  = 1280f;
    private static final float MIN_HEIGHT = 900f;

    /** Actions du menu pause, fournies par l'écran de jeu. */
    public interface Listener {
        /** Le joueur reprend la partie (le menu est déjà fermé). */
        void onResume();
        /** Le joueur recommence le combat (le menu est déjà fermé). */
        void onRestart();
        /** Le joueur revient au menu principal (le menu est déjà fermé). */
        void onMainMenu();
        /** Le joueur revient à l'écran du mode joué : Exploration ou Tour des épreuves (le menu est déjà fermé). */
        void onModeMenu();
        /** Les effets visuels viennent de passer de normaux à réduits, ou l'inverse. */
        void onEffectsChanged();
    }

    private final Stage       stage;
    private final Image       veil;
    private final OptionsMenu menu;
    private final Listener    listener;
    /** Texte du bouton de retour à l'écran du mode joué (déjà traduit), ou {@code null} s'il n'y en a pas. */
    private final String      modeMenuLabel;
    /** Onglets des options : Visuel, Audio, Accessibilité. */
    private final List<List<OptionsMenu.Entry>> optionTabs;
    private final InputProcessor input;
    /** Lexique des règles, ouvert depuis la page pause. */
    private final LexiconOverlay lexicon;
    private boolean shown;
    private boolean optionsPage;
    /** Ligne sélectionnée au prochain retour sur la page pause (après une confirmation refusée). */
    private int     returnRow;

    /**
     * @param clickSound bruitage des options (celui des boutons du jeu)
     * @param hoverSound bruitage du survol des options
     * @param settings   réglages visuels de l'écran de jeu (ceux que lit sa secousse)
     * @param modeMenuLabel texte du bouton de retour à l'écran du mode joué (« Exploration »,
     *                   « Tour des épreuves »), ou {@code null} : pas de bouton (Entraînement, tutoriel)
     */
    public PauseOverlay(LuckyGame game, Batch batch, HudTextures hud, Sound clickSound, Sound hoverSound,
                        VisualSettings settings, String modeMenuLabel,
                        Listener listener) {
        this.listener = listener;
        this.modeMenuLabel = modeMenuLabel;
        stage = new Stage(new MinimumScreenViewport(MIN_WIDTH, MIN_HEIGHT), batch);
        veil  = new Image(new TextureRegionDrawable(new TextureRegion(hud.pixel)));
        veil.setColor(Palette.VEIL);
        stage.addActor(veil);
        menu = new OptionsMenu(stage, hud, clickSound, hoverSound);
        optionTabs = List.of(
            OptionsMenu.visualEntries(game, settings, new DisplaySettings()),
            OptionsMenu.audioEntries(new AudioSettings()),
            OptionsMenu.accessibilityEntries(settings, listener::onEffectsChanged));

        lexicon = new LexiconOverlay(hud, game.getAssets().buttons, clickSound);
        stage.addActor(lexicon.getActor());

        InputAdapter keyboard = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (lexicon.isShown()) {
                    if (keycode == Input.Keys.ESCAPE) {
                        clickSound.play();
                        lexicon.hide();
                        return true;
                    }
                    return !KeyboardNavigation.isNavigationKey(keycode); // le clavier va de bouton en bouton
                }
                if (keycode == Input.Keys.ESCAPE) {
                    clickSound.play();
                    if (optionsPage) showPausePage();
                    else resume();
                    return true;
                }
                return menu.keyDown(keycode);
            }
        };
        input = new InputMultiplexer(stage, keyboard);
    }

    /** Ouvre le menu sur sa page pause. */
    public void show() {
        shown = true;
        showPausePage();
    }

    /** Ferme le menu sans rien faire d'autre (ex : l'écran de jeu se ferme). */
    public void hide() {
        shown = false;
        if (lexicon.isShown()) lexicon.hide();
    }

    /** @return {@code true} si le menu est ouvert (le jeu est alors figé). */
    public boolean isShown() { return shown; }

    /** @return le processeur d'entrée du menu, à installer tant qu'il est ouvert. */
    public InputProcessor getInput() { return input; }

    /** Page pause : Reprendre, Options, Lexique des règles, Recommencer, retour au mode joué (s'il y en a un), Menu principal. */
    private void showPausePage() {
        optionsPage = false;
        List<OptionsMenu.Entry> entries = new ArrayList<>();
        entries.add(OptionsMenu.Entry.button(Lang.t("Reprendre"), this::resume));
        entries.add(OptionsMenu.Entry.button(Lang.t("Options"), this::showOptionsPage));
        entries.add(OptionsMenu.Entry.button(Lang.t("Lexique des règles"), this::showLexicon));
        entries.add(OptionsMenu.Entry.button(Lang.t("Recommencer"),
            () -> confirm(Lang.t("RECOMMENCER ?"), Lang.t("Oui, recommencer"), 3, listener::onRestart)));
        if (modeMenuLabel != null) {
            entries.add(OptionsMenu.Entry.button(modeMenuLabel,
                () -> confirm(Lang.t("QUITTER LE COMBAT ?"), Lang.t("Oui, quitter"), 4, listener::onModeMenu)));
        }
        int mainMenuRow = entries.size();
        entries.add(OptionsMenu.Entry.button(Lang.t("Menu principal"),
            () -> confirm(Lang.t("QUITTER LE COMBAT ?"), Lang.t("Oui, quitter"), mainMenuRow, listener::onMainMenu)));
        menu.setEntries(Lang.t("PAUSE"), entries, returnRow);
        returnRow = 0;
    }

    /**
     * Demande confirmation avant de quitter ou recommencer le combat (Astra, 2026-12-02) :
     * un clic de travers ne fait plus perdre un chapitre ou un donjon. « Non » est
     * sélectionné d'abord ; Non ou Échap reviennent à la page pause, sur la même ligne.
     */
    private void confirm(String question, String yes, int row, Runnable action) {
        optionsPage = true;
        returnRow = row;
        List<OptionsMenu.Entry> entries = new ArrayList<>();
        entries.add(OptionsMenu.Entry.button(Lang.t("Non, revenir"), this::showPausePage));
        entries.add(OptionsMenu.Entry.button(yes, () -> {
            shown = false;
            action.run();
        }));
        menu.setEntries(question, entries, 0);
    }

    /** Ouvre le lexique des règles par-dessus la page pause ; le menu attend qu'il se ferme. */
    private void showLexicon() {
        menu.setActive(false);
        lexicon.show(() -> menu.setActive(true));
    }

    /** Page des options, sur son premier onglet. */
    private void showOptionsPage() {
        showOptionsPage(0);
    }

    /** Page des options, en onglets (Visuel, Audio, Accessibilité) ; chacun finit par Retour. */
    private void showOptionsPage(int tab) {
        optionsPage = true;
        int rows = 0;
        for (List<OptionsMenu.Entry> page : optionTabs) rows = Math.max(rows, page.size() + 1);
        List<OptionsMenu.Entry> entries = new ArrayList<>(optionTabs.get(tab));
        entries.add(OptionsMenu.Entry.button(Lang.t("Retour"), this::showPausePage));
        List<String> labels = List.of(OptionsMenu.TAB_VISUAL, OptionsMenu.TAB_AUDIO, OptionsMenu.TAB_ACCESSIBILITY)
            .stream().map(Lang::t).toList();
        menu.setEntries(Lang.t("OPTIONS"), new OptionsMenu.Tabs(labels, tab, this::showOptionsPage, rows), entries, 0);
    }

    private void resume() {
        shown = false;
        listener.onResume();
    }

    /** Adapte le voile et centre le panneau (après un redimensionnement de la fenêtre). */
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        float worldWidth  = stage.getViewport().getWorldWidth();
        float worldHeight = stage.getViewport().getWorldHeight();
        veil.setBounds(0f, 0f, worldWidth, worldHeight);
        menu.layout(worldWidth / 2f, worldHeight / 2f);
        lexicon.layout();
    }

    /** Anime et dessine le menu par-dessus le jeu, s'il est ouvert. */
    public void render(float delta) {
        if (!shown) return;
        stage.getViewport().apply();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void dispose() {
        stage.dispose();
        menu.dispose();
        lexicon.dispose();
    }
}
