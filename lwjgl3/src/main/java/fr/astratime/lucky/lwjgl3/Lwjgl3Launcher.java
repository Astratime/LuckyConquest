package fr.astratime.lucky.lwjgl3;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import fr.astratime.lucky.LuckyGame;
import fr.astratime.lucky.progress.CrashReport;
import fr.astratime.lucky.settings.DisplaySettings;

/** Launches the desktop (LWJGL3) application. */
public class Lwjgl3Launcher {
    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return; // This handles macOS support and helps on Windows.
        // Ouvert hors de Steam alors que le jeu y est vendu : Steam le relance (dès que l'App ID est connu).
        if (SteamStore.restartThroughSteamIfNeeded()) return;
        // Plantage : l'erreur est écrite dans ~/.prefs/lucky-conquest-crash.log, et le Croupier le dira au prochain lancement.
        try {
            createApplication();
        } catch (Throwable error) {
            CrashReport.write(CrashReport.DEFAULT_FILE, error);
            throw error;
        }
    }

    private static Lwjgl3Application createApplication() {
        LuckyGame game = new LuckyGame(new Lwjgl3ScreenModes());
        game.setStorePlatform(SteamStore.start()); // Steam : succès et overlay ; sans Steam, rien ne change
        Lwjgl3ApplicationConfiguration configuration = getDefaultConfiguration();
        // Fenêtre quittée (autre fenêtre active, ou réduite) : pause du combat et son coupé ; retrouvée : le son revient.
        configuration.setWindowListener(new Lwjgl3WindowAdapter() {
            @Override public void focusLost()   { game.onWindowFocus(false); }
            @Override public void focusGained() { game.onWindowFocus(true); }
            @Override public void iconified(boolean isIconified) { game.onWindowFocus(!isIconified); }
        });
        return new Lwjgl3Application(game, configuration);
    }

    private static Lwjgl3ApplicationConfiguration getDefaultConfiguration() {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Lucky Conquest");
        //// Vsync limits the frames per second to what your hardware can display, and helps eliminate
        //// screen tearing. This setting doesn't always work on Linux, so the line after is a safeguard.
        configuration.useVsync(true);
        //// Limits FPS to the refresh rate of the currently active monitor, plus 1 to try to match fractional
        //// refresh rates. The Vsync setting above should limit the actual FPS to match the monitor.
        configuration.setForegroundFPS(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1);
        //// If you remove the above line and set Vsync to false, you can get unlimited FPS, which can be
        //// useful for testing performance, but can also be very stressful to some hardware.
        //// You may also need to configure GPU drivers to fully disable Vsync; this can cause screen tearing.

        // Mode d'affichage choisi dans les options (fenêtre agrandie par défaut), relu
        // avant l'ouverture de la fenêtre, là où le jeu range ses préférences.
        Preferences preferences = new Lwjgl3Preferences(DisplaySettings.PREFERENCES, ".prefs/");
        Lwjgl3ScreenModes.configure(configuration, new DisplaySettings(preferences).getScreenMode());
        //// You can change these files; they are in lwjgl3/src/main/resources/ .
        //// They can also be loaded from the root of assets/ .
        configuration.setWindowIcon("libgdx128.png", "libgdx64.png", "libgdx32.png", "libgdx16.png");

        //// This could improve compatibility with Windows machines with buggy OpenGL drivers, Macs
        //// with Apple Silicon that have to emulate compatibility with OpenGL anyway, and more.
        //// This uses the dependency `com.badlogicgames.gdx:gdx-lwjgl3-angle` to function.
        //// You would need to add this line to lwjgl3/build.gradle , below the dependency on `gdx-backend-lwjgl3`:
        ////     implementation "com.badlogicgames.gdx:gdx-lwjgl3-angle:$gdxVersion"
        //// You can choose to add the following line and the mentioned dependency if you want; they
        //// are not intended for games that use GL30 (which is compatibility with OpenGL ES 3.0).
        //// Know that it might not work well in some cases.
//        configuration.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.ANGLE_GLES20, 0, 0);

        return configuration;
    }
}
