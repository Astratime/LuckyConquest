package fr.astratime.lucky.lwjgl3;

import com.codedisaster.steamworks.SteamAPI;
import com.codedisaster.steamworks.SteamException;
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3;
import com.codedisaster.steamworks.SteamUserStats;
import com.codedisaster.steamworks.SteamUserStatsCallback;
import fr.astratime.lucky.platform.StorePlatform;

import java.util.HashSet;
import java.util.Set;

/**
 * Steam, par steamworks4j : succès Steam et overlay. Ne démarre que si le client Steam
 * tourne et reconnaît le jeu (lancé depuis Steam, ou {@code steam_appid.txt} dans le
 * dossier de travail pendant le développement) ; sinon le jeu tourne sans Steam.
 *
 * <p>Les noms d'API des succès Steam sont ceux de l'énumération {@code Achievement}
 * (ex : {@code FIRST_WIN}) : ils doivent être créés à l'identique dans Steamworks.</p>
 */
final class SteamStore implements StorePlatform {

    /**
     * Identifiant Steam du jeu (App ID), donné par Steamworks. Tant qu'il vaut 0, le jeu
     * ne se relance pas par Steam quand on l'ouvre en dehors.
     */
    static final int APP_ID = 0;

    /** Après un succès débloqué, on attend un peu avant d'enregistrer (plusieurs succès d'un coup = un seul envoi). */
    private static final int STORE_DELAY_FRAMES = 30;

    private final SteamUserStats stats;
    private final Set<String> unlocked = new HashSet<>();
    private int storeCountdown = -1;

    private SteamStore() {
        stats = new SteamUserStats(new SteamUserStatsCallback() { });
    }

    /**
     * Charge les bibliothèques de Steam. À appeler au tout début du lancement.
     *
     * @return {@code true} si le jeu a été ouvert hors de Steam alors qu'il doit passer par lui :
     *         Steam le relance, ce lancement-ci doit s'arrêter
     */
    static boolean restartThroughSteamIfNeeded() {
        if (APP_ID == 0 || !loadLibraries()) return false;
        try {
            return SteamAPI.restartAppIfNecessary(APP_ID);
        } catch (SteamException | LinkageError e) {
            return false;
        }
    }

    /** @return Steam prêt, ou {@link StorePlatform#NONE} si Steam ne répond pas */
    static StorePlatform start() {
        if (!loadLibraries()) return StorePlatform.NONE;
        try {
            if (!SteamAPI.init()) return StorePlatform.NONE;
            return new SteamStore();
        } catch (SteamException | LinkageError | RuntimeException e) {
            return StorePlatform.NONE;
        }
    }

    private static boolean loaded;
    private static boolean loadTried;

    private static boolean loadLibraries() {
        if (loadTried) return loaded;
        loadTried = true;
        try {
            loaded = SteamAPI.loadLibraries(new SteamLibraryLoaderLwjgl3());
        } catch (Throwable e) { // bibliothèque native absente ou illisible : pas de Steam, le jeu continue
            loaded = false;
        }
        return loaded;
    }

    @Override public String name() { return "Steam"; }

    @Override
    public void unlock(String id) {
        if (!unlocked.add(id)) return;
        if (stats.setAchievement(id)) storeCountdown = STORE_DELAY_FRAMES;
    }

    @Override
    public void update() {
        if (SteamAPI.isSteamRunning()) SteamAPI.runCallbacks();
        if (storeCountdown > 0 && --storeCountdown == 0) {
            stats.storeStats();
            storeCountdown = -1;
        }
    }

    @Override
    public void dispose() {
        if (storeCountdown > 0) stats.storeStats();
        stats.dispose();
        SteamAPI.shutdown();
    }
}
