package fr.astratime.lucky.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Disposable;
import fr.astratime.lucky.settings.AudioSettings;

/**
 * Musique de fond d'un écran, jouée en boucle. Son volume est celui du réglage
 * « Musique » ({@link AudioSettings}) multiplié par {@code level}, gardé bas pour
 * ne pas couvrir les bruitages ; il suit le réglage dès qu'il change.
 *
 * <p>Les changements se font en fondu : une nouvelle musique ({@link #switchTo}) monte
 * pendant que l'ancienne s'éteint, et la musique baissée derrière une cinématique
 * ({@link #setDucked}) remonte doucement. {@link #update()} fait avancer ces fondus.
 */
public class BackgroundMusic implements Disposable {

    /** Volume gardé quand la musique s'efface derrière une cinématique. */
    private static final float DUCKED = 0.15f;
    /** Secondes pour que l'ancienne musique s'éteigne. */
    static final float FADE_OUT = 1f;
    /** Secondes pour que la nouvelle musique monte à son volume. */
    static final float FADE_IN = 2f;
    /** Secondes pour baisser ou remonter la musique autour d'une cinématique. */
    static final float DUCK_TIME = 0.6f;
    /** Pas de temps maximal compté par image : un écran qui charge ne saute pas tout le fondu. */
    private static final float MAX_STEP = 0.1f;

    private Music               music;
    private String              path;
    private boolean             playing;
    private final AudioSettings audio;
    private final float         level;
    private float               applied = -1f;
    private boolean             ducked;
    /** Part du volume atteinte par la musique en cours (0 : muette, 1 : pleine). */
    private float               fadeIn = 1f;
    /** Part du volume gardée derrière une cinématique (1 : pleine, {@link #DUCKED} : baissée). */
    private float               duck = 1f;
    /** L'ancienne musique qui s'éteint après un {@link #switchTo}, ou {@code null}. */
    private Music               fading;
    private float               fadingVolume;

    /**
     * @param path  chemin interne du fichier (ex : "music/combat.ogg")
     * @param level volume de la musique quand le réglage est à 100 %
     */
    public BackgroundMusic(String path, AudioSettings audio, float level) {
        this.audio = audio;
        this.level = level;
        load(path);
    }

    private void load(String path) {
        this.path  = path;
        this.music = Gdx.audio.newMusic(Gdx.files.internal(path));
        music.setLooping(true);
        applied = -1f;
    }

    /** Lance la musique, ou la laisse continuer si elle joue déjà. */
    public void play() {
        update();
        music.play();
        playing = true;
    }

    /**
     * Lance la musique en la faisant monter depuis le silence (entrée dans un combat),
     * ou la laisse continuer si elle joue déjà.
     */
    public void playFadingIn() {
        if (!playing) fadeIn = 0f;
        play();
    }

    /** Arrête la musique ; {@link #play()} la relancera du début. */
    public void stop() {
        music.stop();
        playing = false;
        stopFading();
    }

    /**
     * Passe à la musique {@code path}, ou à {@code fallback} si son fichier n'existe
     * pas ; elle reprend du début et, si la précédente jouait, monte pendant que la
     * précédente s'éteint. Rien ne change si c'est déjà celle-là.
     */
    public void switchTo(String path, String fallback) {
        String next = Gdx.files.internal(path).exists() ? path : fallback;
        if (next.equals(this.path)) return;
        stopFading();
        if (playing && applied > 0f) { // elle s'éteint doucement au lieu de couper net
            fading = music;
            fadingVolume = applied;
        } else {
            music.stop();
            music.dispose();
        }
        load(next);
        fadeIn = playing ? 0f : 1f;
        if (playing) play();
    }

    /** Applique le réglage « Musique » s'il a changé et fait avancer les fondus ; à appeler à chaque image. */
    public void update() {
        float step = Gdx.graphics == null ? 0f : Math.min(MAX_STEP, Gdx.graphics.getDeltaTime());
        if (fading != null) {
            fadingVolume -= level * step / FADE_OUT;
            if (fadingVolume <= 0f) stopFading();
            else fading.setVolume(fadingVolume);
        }
        fadeIn = Math.min(1f, fadeIn + step / FADE_IN);
        duck = approach(duck, ducked ? DUCKED : 1f, (1f - DUCKED) * step / DUCK_TIME);
        // Coupée sans qu'on l'ait arrêtée (flux interrompu, périphérique audio changé) : on la relance.
        if (playing && !music.isPlaying()) music.play();
        float volume = level * audio.effectiveMusicVolume() * duck * fadeIn;
        if (volume == applied) return;
        applied = volume;
        music.setVolume(volume);
    }

    /** @return {@code value} rapproché de {@code target} d'au plus {@code maxStep}. */
    static float approach(float value, float target, float maxStep) {
        if (value < target) return Math.min(target, value + maxStep);
        return Math.max(target, value - maxStep);
    }

    /** Baisse la musique (pendant une cinématique) ou lui rend son volume, en fondu. */
    public void setDucked(boolean ducked) {
        this.ducked = ducked;
        update();
    }

    private void stopFading() {
        if (fading == null) return;
        fading.stop();
        fading.dispose();
        fading = null;
    }

    @Override
    public void dispose() {
        stopFading();
        music.stop();
        music.dispose();
    }
}
