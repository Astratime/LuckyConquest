package fr.astratime.lucky.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import fr.astratime.lucky.input.FocusNavigation.Direction;

/**
 * Tout le jeu au clavier, sans souris, sur tous les écrans : les touches qu'un écran ne
 * prend pas lui-même déplacent le cadre doré de la manette (voir {@link GamepadInput}) d'un
 * élément cliquable à l'autre, et le cliquent.
 * <ul>
 *   <li>flèches, ou ZQSD (AZERTY) / WASD (QWERTY) : élément le plus proche dans cette direction ;</li>
 *   <li>Tab / Maj + Tab : élément suivant / précédent (de haut en bas, de gauche à droite) ;</li>
 *   <li>Entrée ou Espace : clic sur l'élément encadré ; Maj + Entrée ou la touche Menu : clic droit ;</li>
 *   <li>Page haut / Page bas : molette (listes, textes longs).</li>
 * </ul>
 * Les touches sont lues à leur place sur le clavier (libGDX donne la touche physique, nommée
 * comme sur un QWERTY) : la rangée ZQSD d'un AZERTY arrive comme WASD, et la rangée des
 * chiffres donne 1 à 8 sans Maj. Les raccourcis propres à un écran passent toujours d'abord ;
 * {@link #install} ajoute cette couche derrière le processeur de l'écran actif.
 */
public final class KeyboardNavigation {

    private final GamepadInput focus;

    /** @param focus le cadre doré partagé avec la manette */
    public KeyboardNavigation(GamepadInput focus) {
        this.focus = focus;
    }

    /**
     * Ajoute la couche clavier derrière le processeur de l'écran actif, s'il ne l'a pas déjà.
     * À appeler à chaque image (un écran pose son processeur quand il s'affiche).
     */
    public void install() {
        InputProcessor current = Gdx.input.getInputProcessor();
        if (current == null || current instanceof Root) return;
        Gdx.input.setInputProcessor(new Root(current));
    }

    /**
     * Le processeur de l'écran, suivi de la couche clavier (qui ne reçoit que ce qu'il n'a pas
     * pris). Deux exceptions : Entrée clique d'abord l'élément encadré s'il y en a un (sinon un
     * menu validerait sa propre ligne, pas celle qu'on voit encadrée), et quand l'écran déplace
     * lui-même sa sélection (flèches d'un menu), le cadre s'efface pour ne pas en montrer deux.
     */
    private final class Root extends InputMultiplexer {
        private final Fallback fallback = new Fallback(this);

        Root(InputProcessor screen) {
            super(screen);
        }

        @Override
        public boolean keyDown(int keycode) {
            boolean enter = keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER;
            if (enter && focus.hasKeyboardFocus(this)) {
                return focus.keyboardClick(this, shiftHeld() ? Input.Buttons.RIGHT : Input.Buttons.LEFT);
            }
            if ((enter || keycode == Input.Keys.SPACE) && enterTarget(this)) return true;
            if (super.keyDown(keycode)) {
                if (direction(keycode) != null || keycode == Input.Keys.TAB) focus.forgetFocus();
                return true;
            }
            return fallback.keyDown(keycode);
        }
    }

    private final class Fallback extends InputAdapter {
        private final Root root;

        Fallback(Root root) {
            this.root = root;
        }

        @Override
        public boolean keyDown(int keycode) {
            Direction direction = direction(keycode);
            if (direction != null) return focus.keyboardMove(root, direction);
            switch (keycode) {
                case Input.Keys.TAB:
                    return focus.keyboardTab(root, !shiftHeld());
                case Input.Keys.ENTER:
                case Input.Keys.NUMPAD_ENTER:
                case Input.Keys.SPACE:
                    return focus.keyboardClick(root, shiftHeld() && keycode != Input.Keys.SPACE
                        ? Input.Buttons.RIGHT : Input.Buttons.LEFT);
                case Input.Keys.MENU:
                    return focus.keyboardClick(root, Input.Buttons.RIGHT);
                case Input.Keys.PAGE_UP:
                    return root.scrolled(0f, -3f);
                case Input.Keys.PAGE_DOWN:
                    return root.scrolled(0f, 3f);
                default:
                    return false;
            }
        }
    }

    /**
     * Élément qui attend un clic n'importe où (la bulle du Croupier, « Clic pour continuer ») :
     * Entrée ou Espace le lui donnent, avant l'écran dessous.
     */
    public interface EnterTarget {
        /** @return {@code true} si la touche a servi (sinon elle continue vers l'écran) */
        boolean onEnter();
    }

    /** @return {@code true} si un {@link EnterTarget} visible de l'écran a pris la touche */
    private static boolean enterTarget(InputProcessor input) {
        com.badlogic.gdx.scenes.scene2d.Stage stage = GamepadInput.findStage(input);
        return stage != null && enterTarget(stage.getRoot());
    }

    private static boolean enterTarget(com.badlogic.gdx.scenes.scene2d.Group group) {
        com.badlogic.gdx.scenes.scene2d.Actor[] children = group.getChildren().begin();
        try {
            for (int i = group.getChildren().size - 1; i >= 0; i--) { // du dessus vers le dessous
                com.badlogic.gdx.scenes.scene2d.Actor child = children[i];
                if (!child.isVisible()) continue;
                if (child instanceof EnterTarget target && target.onEnter()) return true;
                if (child instanceof com.badlogic.gdx.scenes.scene2d.Group g && enterTarget(g)) return true;
            }
        } finally {
            group.getChildren().end();
        }
        return false;
    }

    /** @return la direction d'une flèche ou d'une touche ZQSD / WASD (à sa place sur le clavier), sinon {@code null} */
    static Direction direction(int keycode) {
        return switch (keycode) {
            case Input.Keys.UP, Input.Keys.W -> Direction.UP;       // Z sur un AZERTY
            case Input.Keys.DOWN, Input.Keys.S -> Direction.DOWN;
            case Input.Keys.LEFT, Input.Keys.A -> Direction.LEFT;   // Q sur un AZERTY
            case Input.Keys.RIGHT, Input.Keys.D -> Direction.RIGHT;
            default -> null;
        };
    }

    /**
     * @return {@code true} pour une touche de la couche clavier (déplacer le cadre, cliquer) :
     *         un écran occupé (choix, fiche ouverte) la laisse passer au lieu de l'avaler
     */
    public static boolean isNavigationKey(int keycode) {
        return direction(keycode) != null || keycode == Input.Keys.TAB || keycode == Input.Keys.ENTER
            || keycode == Input.Keys.NUMPAD_ENTER || keycode == Input.Keys.SPACE || keycode == Input.Keys.MENU
            || keycode == Input.Keys.PAGE_UP || keycode == Input.Keys.PAGE_DOWN;
    }

    /** @return {@code true} si une touche Maj est enfoncée */
    public static boolean shiftHeld() {
        return Gdx.input != null
            && (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT));
    }
}
