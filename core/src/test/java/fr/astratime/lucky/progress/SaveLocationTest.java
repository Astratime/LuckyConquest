package fr.astratime.lucky.progress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SaveLocationTest {

    @TempDir Path tmp;

    @Test
    void standardFolderPerSystem() {
        Path home = Path.of("/home/joueur");
        assertEquals(Path.of("C:/Users/J/AppData/Roaming", "LuckyConquest"),
            SaveLocation.standardFolder("Windows 11", Map.of("APPDATA", "C:/Users/J/AppData/Roaming"), home));
        assertEquals(home.resolve("Library/Application Support/LuckyConquest"),
            SaveLocation.standardFolder("Mac OS X", Map.of(), home));
        assertEquals(home.resolve(".local/share/LuckyConquest"),
            SaveLocation.standardFolder("Linux", Map.of(), home));
        assertEquals(Path.of("/data/xdg/LuckyConquest"),
            SaveLocation.standardFolder("Linux", Map.of("XDG_DATA_HOME", "/data/xdg"), home));
        assertEquals(home.resolve(".local/share/LuckyConquest"),
            SaveLocation.standardFolder("Linux", Map.of("XDG_DATA_HOME", "relatif"), home));
    }

    @Test
    void oldGamesAreCopiedOnceAndKept() throws Exception {
        SaveSlots legacy = new SaveSlots(tmp.resolve("prefs"));
        SaveSlots target = new SaveSlots(tmp.resolve("nouveau"));
        Files.createDirectories(legacy.folder());
        Files.writeString(legacy.file(1), "partie 1", StandardCharsets.UTF_8);
        Files.writeString(legacy.file(3), "partie 3", StandardCharsets.UTF_8);
        legacy.setLastUsed(3);

        assertTrue(SaveLocation.migrate(legacy, target));
        assertEquals("partie 1", Files.readString(target.file(1), StandardCharsets.UTF_8));
        assertEquals("partie 3", Files.readString(target.file(3), StandardCharsets.UTF_8));
        assertEquals(3, target.lastUsed());
        assertTrue(Files.exists(legacy.file(1)), "l'ancienne partie reste en place");

        // Le nouveau dossier a des parties : plus rien n'est recopié par-dessus.
        Files.writeString(legacy.file(1), "plus ancienne", StandardCharsets.UTF_8);
        assertFalse(SaveLocation.migrate(legacy, target));
        assertEquals("partie 1", Files.readString(target.file(1), StandardCharsets.UTF_8));
    }

    @Test
    void nothingToCopyWithoutOldGames() {
        assertFalse(SaveLocation.migrate(new SaveSlots(tmp.resolve("vide")), new SaveSlots(tmp.resolve("nouveau"))));
        assertFalse(Files.exists(tmp.resolve("nouveau")));
    }
}
