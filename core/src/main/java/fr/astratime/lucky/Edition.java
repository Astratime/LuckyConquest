package fr.astratime.lucky;

/**
 * Édition du jeu en cours : développement (par défaut) ou version Steam.
 *
 * <p>La version Steam est fabriquée avec {@code -Psteam} : le lanceur trouve alors le
 * marqueur {@link #STEAM_MARKER} dans le .jar et appelle {@link #markSteam()} avant de
 * créer le jeu. Dans cette édition, le <b>mode ADMIN</b> (qui ouvre tout le contenu) n'existe
 * pas : il n'apparaît pas dans les Options et ne peut pas être activé.</p>
 */
public final class Edition {

    /** Ressource ajoutée au .jar par {@code -Psteam} (voir lwjgl3/build.gradle). */
    public static final String STEAM_MARKER = "/lucky-edition-steam";

    private static volatile boolean steam;

    private Edition() {}

    /** Passe le jeu en édition Steam (appelé par le lanceur, avant la création du jeu). */
    public static void markSteam() { steam = true; }

    /** @return vrai dans la version Steam. */
    public static boolean isSteam() { return steam; }

    /** @return vrai si le mode ADMIN peut être activé (jamais dans la version Steam). */
    public static boolean isAdminAvailable() { return !steam; }

    /** Pour les tests : revient à l'édition de développement. */
    public static void reset() { steam = false; }
}
