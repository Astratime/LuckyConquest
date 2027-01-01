package fr.astratime.lucky.views;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import fr.astratime.lucky.assets.ExplorationArt;
import fr.astratime.lucky.entities.exploration.Place;

/**
 * Petits mouvements sur la carte d'un lieu de l'Exploration, dessinés par-dessus son image
 * (retour d'un testeur, 2027-01-01 ; Astra : « commencer par des petits mouvements simples,
 * sur quelques décors de test »). Des pixels qui clignotent, qui courent ou qui montent,
 * sur la grille de la carte ({@link ExplorationArt#MAP_WIDTH} x {@link ExplorationArt#MAP_HEIGHT}) :
 * <ul>
 *   <li>Fête foraine : les étoiles scintillent, les guirlandes d'ampoules chassent, une lumière
 *       fait le tour de la grande roue ;</li>
 *   <li>Désert de Braise : le cratère rougeoie, sa fumée monte, le vent pousse du sable, l'oasis scintille.</li>
 * </ul>
 * Les autres lieux restent immobiles pour l'instant. À placer exactement sur l'image de la carte.
 */
public class MapLife extends Actor {

    private static final int MW = ExplorationArt.MAP_WIDTH, MH = ExplorationArt.MAP_HEIGHT;

    /** Étoiles du ciel de la Fête foraine : x, y, décalage de phase. */
    private static final int[][] FAIR_STARS = {{6, 2}, {19, 5}, {41, 1}, {55, 4}, {88, 2}, {97, 5}, {140, 3}, {152, 1}, {66, 6}, {110, 2}};
    private static final Color[] BULBS = {hex("ffd54a"), hex("ff6a4a"), hex("6ad8ff"), hex("ff9ad8")};
    private static final Color STAR      = hex("fff2a0");
    private static final Color WHEEL_LIT = hex("fffbe0");
    private static final Color LAVA_HOT  = hex("ffe27a");
    private static final Color SAND_LIGHT = hex("fff0c8");
    /** Grains de sable du Désert : ligne (y), vitesse (pixels de carte par seconde). */
    private static final int[][] SAND_GRAINS = {{34, 14}, {48, 19}, {62, 12}, {80, 17}, {88, 22}, {40, 10}};
    private static final Color SMOKE     = hex("8a8a98");
    private static final Color SPARKLE   = hex("e8f8ff");
    /** Reflets de l'oasis du Désert : x, y. */
    private static final int[][] OASIS_SPARKLES = {{96, 69}, {101, 71}, {108, 68}, {112, 71}, {104, 73}};

    private final TextureRegion pixel;
    private final Color tint = new Color();
    private Place place;
    private float time;

    /** @param pixel un pixel blanc (teinté à chaque dessin) */
    public MapLife(TextureRegion pixel) {
        this.pixel = pixel;
        setTouchable(Touchable.disabled);
    }

    /** Montre les mouvements du lieu {@code place} ({@code null} : aucun, ex. un lieu encore fermé). */
    public void setPlace(Place place) {
        this.place = place;
    }

    /** @return {@code true} si le lieu {@code place} a des mouvements sur sa carte. */
    public static boolean isAnimated(Place place) {
        return place == Place.FOIRE || place == Place.DESERT;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (place == null) return;
        Color before = batch.getColor().cpy();
        switch (place) {
            case FOIRE  -> drawFair(batch, parentAlpha);
            case DESERT -> drawDesert(batch, parentAlpha);
            default     -> { }
        }
        batch.setColor(before);
    }

    private void drawFair(Batch batch, float alpha) {
        // Les étoiles scintillent, chacune à son rythme.
        for (int i = 0; i < FAIR_STARS.length; i++) {
            float glow = 0.5f + 0.5f * MathUtils.sin(time * 2.2f + i * 1.7f);
            if (glow > 0.35f) dot(batch, FAIR_STARS[i][0], FAIR_STARS[i][1], STAR, glow * alpha);
        }
        // Les guirlandes : les couleurs avancent d'une ampoule quatre fois par seconde.
        int step = (int) (time * 4f);
        for (int x = 0; x < MW; x += 3) {
            int y = 46 + Math.round(4f * Math.abs(MathUtils.sin(x / 26f * MathUtils.PI)));
            dot(batch, x, y, BULBS[Math.floorMod(x / 3 - step, BULBS.length)], alpha);
        }
        // Une lumière fait le tour de la grande roue (centre 122, 10 ; rayons 16 x 9), avec sa traîne.
        for (int trail = 0; trail < 3; trail++) {
            float angle = -time * 1.6f + trail * 0.18f;
            int x = Math.round(122 + 16 * MathUtils.cos(angle));
            int y = Math.round(10 - 9 * MathUtils.sin(angle));
            dot(batch, x, y, WHEEL_LIT, alpha * (1f - trail * 0.3f));
        }
    }

    private void drawDesert(Batch batch, float alpha) {
        // Le cratère rougeoie (la coulée elle-même est cachée par l'entrée du Volcan).
        float heat = 0.5f + 0.5f * MathUtils.sin(time * 3.5f);
        for (int x = 134; x <= 142; x++) {
            for (int y = 2; y <= 4; y++) if ((x + y + (int) (time * 6f)) % 3 == 0) dot(batch, x, y, LAVA_HOT, alpha * heat);
        }
        // Du sable soufflé par le vent file sur les dunes, de gauche à droite.
        for (int grain = 0; grain < SAND_GRAINS.length; grain++) {
            float x = (time * SAND_GRAINS[grain][1] + grain * 37f) % (MW + 20f) - 10f;
            int y = SAND_GRAINS[grain][0] + Math.round(MathUtils.sin(x / 9f));
            dot(batch, Math.round(x), y, SAND_LIGHT, alpha);
            dot(batch, Math.round(x) - 1, y, SAND_LIGHT, alpha * 0.5f);
        }
        // La fumée : trois bouffées montent du cratère en penchant vers la droite, et s'effacent.
        for (int puff = 0; puff < 3; puff++) {
            float life = (time * 0.35f + puff / 3f) % 1f;
            float cx = 137f + life * 10f, cy = 3f - life * 6f;
            float radius = 1f + life * 1.5f;
            float fade = alpha * 0.7f * (1f - life);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (dx * dx + dy * dy <= radius * radius) dot(batch, Math.round(cx) + dx, Math.round(cy) + dy, SMOKE, fade);
                }
            }
        }
        // L'oasis : des reflets qui s'allument et s'éteignent sur l'eau.
        for (int i = 0; i < OASIS_SPARKLES.length; i++) {
            float glow = MathUtils.sin(time * 3f + i * 2.3f);
            if (glow > 0.6f) dot(batch, OASIS_SPARKLES[i][0], OASIS_SPARKLES[i][1], SPARKLE, alpha * (glow - 0.6f) / 0.4f);
        }
    }

    /** Dessine le pixel de carte ({@code x}, {@code y}) (y vers le bas, comme les dessins), s'il est sur la carte. */
    private void dot(Batch batch, int x, int y, Color color, float alpha) {
        if (x < 0 || y < 0 || x >= MW || y >= MH || alpha <= 0f) return;
        float scale = getWidth() / MW;
        batch.setColor(tint.set(color.r, color.g, color.b, color.a * Math.min(1f, alpha) * getColor().a));
        batch.draw(pixel, getX() + x * scale, getY() + (MH - 1 - y) * scale, scale, scale);
    }

    private static Color hex(String rgb) {
        return Color.valueOf(rgb);
    }
}
