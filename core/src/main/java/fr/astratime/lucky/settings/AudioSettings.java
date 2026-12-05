package fr.astratime.lucky.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Volumes mémorisés d'une partie à l'autre, par paliers de {@link #STEP} :
 * celui des bruitages (appliqué à chaque son joué, voir
 * {@link fr.astratime.lucky.assets.VolumeSound}) et celui de la musique.
 */
public class AudioSettings {

    /** Écart entre deux paliers de volume. */
    public static final float STEP = 0.1f;   // 10 % (25 % avant le 2026-12-02)

    private static final String PREFERENCES  = "lucky-conquest";
    private static final String SOUND_VOLUME = "soundVolume";
    private static final String MUSIC_VOLUME = "musicVolume";
    private static final String BACKGROUND_SOUND = "backgroundSound";
    private static final String MUTED        = "muted";

    /** {@code true} quand la fenêtre du jeu n'est plus au premier plan (réduite ou autre fenêtre active). */
    private static volatile boolean inBackground;

    private final Preferences preferences = Gdx.app.getPreferences(PREFERENCES);

    /** @return le volume des bruitages, de 0 à 1. */
    public float getSoundVolume() { return preferences.getFloat(SOUND_VOLUME, 1f); }

    /** @return le volume de la musique, de 0 à 1. */
    public float getMusicVolume() { return preferences.getFloat(MUSIC_VOLUME, 1f); }

    /** @return le volume des bruitages vraiment appliqué : 0 si la fenêtre est quittée et le son coupé en arrière-plan. */
    public float effectiveSoundVolume() { return silenced() ? 0f : getSoundVolume(); }

    /** @return le volume de la musique vraiment appliqué : 0 si la fenêtre est quittée et le son coupé en arrière-plan. */
    public float effectiveMusicVolume() { return silenced() ? 0f : getMusicVolume(); }

    private boolean silenced() { return isMuted() || (inBackground && !isBackgroundSound()); }

    /** @return {@code true} si tout le son est coupé (touche N ou Options > Audio), mémorisé d'une partie à l'autre. */
    public boolean isMuted() { return preferences.getBoolean(MUTED, false); }

    /** Coupe ou remet tout le son (musique et bruitages), sans toucher aux volumes réglés. */
    public void toggleMuted() {
        preferences.putBoolean(MUTED, !isMuted());
        preferences.flush();
    }

    /** @return {@code true} si le son continue quand la fenêtre est quittée (coupé par défaut, 2026-12-02). */
    public boolean isBackgroundSound() { return preferences.getBoolean(BACKGROUND_SOUND, false); }

    /** Garde ({@code true}) ou coupe le son quand la fenêtre est quittée. */
    public void setBackgroundSound(boolean kept) {
        preferences.putBoolean(BACKGROUND_SOUND, kept);
        preferences.flush();
    }

    /** La fenêtre du jeu passe en arrière-plan ({@code true}) ou revient au premier plan. */
    public static void setInBackground(boolean background) { inBackground = background; }

    /** Monte ({@code direction} > 0) ou baisse d'un palier le volume des bruitages, entre 0 et 1. */
    public void stepSoundVolume(int direction) { step(SOUND_VOLUME, getSoundVolume(), direction); }

    /** Monte ({@code direction} > 0) ou baisse d'un palier le volume de la musique, entre 0 et 1. */
    public void stepMusicVolume(int direction) { step(MUSIC_VOLUME, getMusicVolume(), direction); }

    private void step(String key, float current, int direction) {
        float next = Math.clamp(current + Math.signum(direction) * STEP, 0f, 1f);
        preferences.putFloat(key, Math.round(next / STEP) * STEP); // pile sur un palier, même venant des anciens 25 %
        preferences.flush();
    }

    /** @return le volume en pourcentage arrondi, pour l'affichage (ex : 75). */
    public static int percent(float volume) {
        return Math.round(volume * 100f);
    }
}
