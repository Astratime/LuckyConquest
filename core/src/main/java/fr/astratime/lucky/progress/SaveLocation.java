package fr.astratime.lucky.progress;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;

/**
 * Dossier des sauvegardes : le dossier standard des données de jeu de chaque système,
 * celui que Steam Cloud sait synchroniser.
 * <ul>
 *   <li>Windows : {@code %APPDATA%\LuckyConquest} ;</li>
 *   <li>macOS : {@code ~/Library/Application Support/LuckyConquest} ;</li>
 *   <li>Linux (Steam Deck) : {@code $XDG_DATA_HOME/LuckyConquest}, sinon {@code ~/.local/share/LuckyConquest}.</li>
 * </ul>
 * Les parties enregistrées avant (dans {@code ~/.prefs}) y sont <b>copiées</b> au premier
 * lancement, si le nouveau dossier n'a encore aucune partie ; l'ancien dossier reste tel
 * quel (rien n'est effacé). Les réglages, journaux et rapports de plantage restent dans
 * {@code ~/.prefs} : ils ne suivent pas le joueur d'un ordinateur à l'autre.
 */
public final class SaveLocation {

    /** Nom du dossier du jeu dans le dossier de données du système. */
    public static final String FOLDER_NAME = "LuckyConquest";

    private SaveLocation() {}

    /**
     * @param osName  nom du système ({@code os.name})
     * @param env     variables d'environnement
     * @param home    dossier de l'utilisateur ({@code user.home})
     * @return le dossier standard des sauvegardes sur ce système
     */
    public static Path standardFolder(String osName, Map<String, String> env, Path home) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            String appData = env.get("APPDATA");
            Path base = appData != null && !appData.isBlank() ? Path.of(appData) : home.resolve("AppData").resolve("Roaming");
            return base.resolve(FOLDER_NAME);
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return home.resolve("Library").resolve("Application Support").resolve(FOLDER_NAME);
        }
        String xdg = env.get("XDG_DATA_HOME");
        Path base = xdg != null && !xdg.isBlank() && Path.of(xdg).isAbsolute()
            ? Path.of(xdg) : home.resolve(".local").resolve("share");
        return base.resolve(FOLDER_NAME);
    }

    /**
     * Copie dans {@code target} les parties de {@code legacy} (sauvegardes, copies de
     * secours, dernier emplacement joué) si {@code target} n'a encore aucune partie.
     *
     * @return {@code true} si au moins un fichier a été copié
     */
    public static boolean migrate(SaveSlots legacy, SaveSlots target) {
        if (!target.usedSlots().isEmpty() || legacy.usedSlots().isEmpty()) return false;
        boolean copied = false;
        try {
            Files.createDirectories(target.folder());
            for (String name : legacy.fileNames()) {
                Path from = legacy.folder().resolve(name);
                if (!Files.isRegularFile(from)) continue;
                Files.copy(from, target.folder().resolve(name), StandardCopyOption.COPY_ATTRIBUTES);
                copied = true;
            }
        } catch (IOException e) {
            return copied; // l'ancien dossier reste là : rien n'est perdu, le jeu continue
        }
        return copied;
    }
}
