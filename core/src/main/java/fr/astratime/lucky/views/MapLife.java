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
 * sur quelques décors de test », puis « fais la même chose pour les autres lieux »). Des pixels
 * qui clignotent, qui courent ou qui montent, sur la grille de la carte
 * ({@link ExplorationArt#MAP_WIDTH} x {@link ExplorationArt#MAP_HEIGHT}) :
 * <ul>
 *   <li>Prairie : l'étang scintille, deux papillons volettent, des pétales s'envolent ;</li>
 *   <li>Fête foraine : les étoiles scintillent, les guirlandes d'ampoules chassent, une lumière
 *       fait le tour de la grande roue ;</li>
 *   <li>Rapide de Minuit : la locomotive fume, les étoiles scintillent, les lampadaires vacillent ;</li>
 *   <li>Port : le phare balaie, l'écume va et vient, des mouettes tournent ;</li>
 *   <li>Palace des Neiges : la neige tombe, des fenêtres s'allument, la patinoire brille ;</li>
 *   <li>Mines d'Or : la lave bouillonne, les lanternes vacillent, l'or brille ;</li>
 *   <li>Manoir hanté : des chauves-souris volent, les bougies vacillent, un feu follet erre, la brume glisse ;</li>
 *   <li>Casino Englouti : des bulles montent, deux petits poissons nagent ;</li>
 *   <li>Temple du Destin : les torches flambent, le soleil rayonne, les étoiles scintillent ;</li>
 *   <li>Désert de Braise : le cratère rougeoie, sa fumée monte, le vent pousse du sable, l'oasis scintille.</li>
 * </ul>
 * À placer exactement sur l'image de la carte, sous les entrées des donjons.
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
    private static final Color WHITE     = hex("ffffff");
    private static final Color FLAME     = hex("ff9a3a");
    private static final Color GOLD      = hex("ffd54a");
    private static final Color WINDOW    = hex("fff0b0");
    private static final Color BUBBLE    = hex("a8d4ff");
    private static final Color BAT       = hex("0a0812");
    private static final Color WISP      = hex("c8f0e8");
    private static final Color FOG       = hex("c8d0e0");
    private static final Color FOAM      = hex("e8f4ff");

    /** Prairie : reflets de l'étang. */
    private static final int[][] POND_SPARKLES = {{40, 62}, {45, 66}, {50, 63}, {53, 66}, {43, 64}, {48, 61}};
    /** Rapide de Minuit : étoiles, lampadaires (centre de la lampe). */
    private static final int[][] EXPRESS_STARS = {{71, 1}, {128, 1}, {37, 2}, {89, 2}, {110, 2}, {59, 3}, {108, 3},
        {158, 6}, {51, 7}, {146, 7}, {34, 10}, {53, 10}, {10, 12}, {133, 13}, {150, 14}};
    private static final int[][] EXPRESS_LAMPS = {{20, 55}, {54, 55}, {88, 55}, {122, 55}, {156, 55}};
    /** Port : écume sur l'eau (x, y, longueur). */
    private static final int[][] PORT_FOAM = {{8, 78}, {22, 92}, {48, 80}, {60, 93}, {88, 79}, {96, 91}, {110, 86},
        {136, 88}, {150, 80}, {132, 12}, {148, 30}, {140, 48}, {152, 6}, {110, 60}, {128, 66}};
    /** Port : coques des bateaux (x du milieu, y de la ligne d'eau). */
    private static final int[][] PORT_HULLS = {{31, 87}, {71, 91}, {119, 85}};
    /** Palace : fenêtres (coin haut gauche, 3 x 4) ; patinoire : reflets. */
    private static final int[][] PALACE_WINDOWS = {{70, 18}, {76, 18}, {82, 18}, {88, 18}, {58, 30}, {64, 30}, {70, 30},
        {76, 30}, {82, 30}, {88, 30}, {94, 30}, {100, 30}, {58, 37}, {64, 37}, {70, 37}, {76, 37}, {88, 37}, {94, 37},
        {100, 37}, {58, 44}, {64, 44}, {70, 44}, {76, 44}, {88, 44}, {94, 44}, {100, 44}};
    private static final int[][] RINK_SPARKLES = {{11, 50}, {14, 55}, {41, 49}, {45, 54}, {39, 57}, {16, 46}};
    /** Mines : lanternes, pépites. */
    private static final int[][] MINE_LANTERNS = {{50, 20}, {90, 30}, {130, 50}, {20, 60}};
    private static final int[][] MINE_NUGGETS = {{93, 36}, {124, 39}, {43, 43}, {103, 63}, {66, 65}, {42, 66},
        {73, 69}, {28, 73}, {150, 8}};
    /** Manoir : fenêtres éclairées (x, y, largeur, hauteur). */
    private static final int[][] MANOR_WINDOWS = {{77, 12, 3, 7}, {81, 12, 3, 7}, {40, 33, 5, 8}, {68, 33, 5, 8},
        {84, 33, 3, 8}, {110, 33, 5, 8}};
    /** Casino : bulles (x de départ au fond de l'eau, vitesse). */
    private static final int[][] CASINO_BUBBLES = {{20, 11}, {55, 8}, {78, 13}, {100, 9}, {128, 12}, {150, 10}, {38, 14}, {140, 7}};
    private static final Color[] FISH = {hex("ff9a4a"), hex("ffd54a")};
    /** Temple : torches (coin haut gauche de la vasque, 4 de large), étoiles. */
    private static final int[][] TEMPLE_TORCHES = {{49, 48}, {75, 48}, {109, 48}, {149, 34}, {13, 62}};
    private static final int[][] TEMPLE_STARS = {{111, 1}, {23, 2}, {63, 2}, {71, 2}, {137, 3}, {152, 3}, {125, 5},
        {60, 6}, {130, 6}, {96, 8}, {6, 7}};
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
        return place != null;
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
            case PRAIRIE -> drawPrairie(batch, parentAlpha);
            case FOIRE   -> drawFair(batch, parentAlpha);
            case RAPIDE  -> drawExpress(batch, parentAlpha);
            case PORT    -> drawPort(batch, parentAlpha);
            case PALACE  -> drawPalace(batch, parentAlpha);
            case MINES   -> drawMines(batch, parentAlpha);
            case MANOIR  -> drawManor(batch, parentAlpha);
            case CASINO  -> drawCasino(batch, parentAlpha);
            case TEMPLE  -> drawTemple(batch, parentAlpha);
            case DESERT  -> drawDesert(batch, parentAlpha);
        }
        batch.setColor(before);
    }

    private void drawPrairie(Batch batch, float alpha) {
        glints(batch, POND_SPARKLES, SPARKLE, 3f, alpha);
        // Deux papillons volettent en boucle ; leurs ailes battent.
        butterfly(batch, 96 + 14 * MathUtils.sin(time * 0.6f), 60 + 6 * MathUtils.sin(time * 1.3f), BULBS[0], alpha, 0f);
        butterfly(batch, 30 + 12 * MathUtils.cos(time * 0.5f), 46 + 5 * MathUtils.sin(time * 1.1f), BULBS[3], alpha, 1.3f);
        // Des pétales s'envolent avec le vent, de gauche à droite.
        for (int i = 0; i < 5; i++) {
            float x = (time * (9 + i * 2) + i * 41f) % (MW + 10f) - 5f;
            int y = 18 + i * 15 + Math.round(2f * MathUtils.sin(x / 7f + i));
            dot(batch, Math.round(x), y, i % 2 == 0 ? WHITE : BULBS[3], alpha * 0.9f);
        }
    }

    private void butterfly(Batch batch, float cx, float cy, Color color, float alpha, float phase) {
        int x = Math.round(cx), y = Math.round(cy);
        boolean open = MathUtils.sin(time * 14f + phase) > 0f;
        dot(batch, x, y, BAT, alpha * 0.8f);
        int wingY = open ? y : y - 1;
        dot(batch, x - 1, wingY, color, alpha);
        dot(batch, x + 1, wingY, color, alpha);
        if (open) {
            dot(batch, x - 1, y - 1, color, alpha);
            dot(batch, x + 1, y - 1, color, alpha);
        }
    }

    private void drawExpress(Batch batch, float alpha) {
        twinkle(batch, EXPRESS_STARS, STAR, alpha);
        // Les lampadaires vacillent : un halo qui respire autour de chaque lampe.
        for (int i = 0; i < EXPRESS_LAMPS.length; i++) {
            float glow = 0.35f + 0.25f * MathUtils.sin(time * 5f + i * 1.9f) + 0.1f * MathUtils.sin(time * 13f + i);
            halo(batch, EXPRESS_LAMPS[i][0], EXPRESS_LAMPS[i][1], WINDOW, alpha * glow);
        }
        // La locomotive fume : des bouffées sortent de la cheminée et partent en arrière.
        puffs(batch, 142f, 22f, -14f, -14f, 4, 0.45f, alpha);
    }

    private void drawPort(Batch batch, float alpha) {
        // Le phare tourne : son faisceau balaie d'un côté puis de l'autre.
        float turn = MathUtils.cos(time * 1.4f);
        int side = turn >= 0 ? 1 : -1;
        int length = Math.round(22 * Math.abs(turn));
        dot(batch, 112, 1, WINDOW, alpha);
        for (int k = 3; k < 3 + length; k++) {
            float fade = alpha * 0.8f * (1f - (k - 3f) / 25f);
            dot(batch, 112 + side * k, 1 + k / 12, WINDOW, fade);
            if (k < 14) dot(batch, 112 + side * k, 2 + k / 12, WINDOW, fade * 0.5f);
        }
        // L'écume va et vient sur l'eau.
        for (int i = 0; i < PORT_FOAM.length; i++) {
            float life = (time * 0.5f + i * 0.37f) % 1f;
            float fade = alpha * MathUtils.sin(life * MathUtils.PI);
            int x = PORT_FOAM[i][0] + Math.round(life * 3f), y = PORT_FOAM[i][1];
            dot(batch, x, y, FOAM, fade);
            dot(batch, x + 1, y, FOAM, fade);
        }
        // Les bateaux tanguent : de petites vagues lèchent leur coque, d'un bord puis de l'autre.
        for (int i = 0; i < PORT_HULLS.length; i++) {
            int lean = MathUtils.sin(time * 2f + i * 2f) > 0 ? 1 : -1;
            dot(batch, PORT_HULLS[i][0] + lean * 6, PORT_HULLS[i][1], FOAM, alpha * 0.9f);
            dot(batch, PORT_HULLS[i][0] + lean * 7, PORT_HULLS[i][1], FOAM, alpha * 0.5f);
        }
        // Deux mouettes tournent au-dessus de l'eau.
        gull(batch, 142 + 11 * MathUtils.cos(time * 0.8f), 26 + 6 * MathUtils.sin(time * 0.8f), alpha, 0f);
        gull(batch, 60 + 26 * MathUtils.cos(time * 0.35f + 2f), 84 + 3 * MathUtils.sin(time * 0.7f), alpha, 1.7f);
    }

    private void gull(Batch batch, float cx, float cy, float alpha, float phase) {
        int x = Math.round(cx), y = Math.round(cy);
        int tip = MathUtils.sin(time * 6f + phase) > 0 ? -1 : 0;
        dot(batch, x, y, WHITE, alpha);
        dot(batch, x - 1, y - 1, WHITE, alpha);
        dot(batch, x + 1, y - 1, WHITE, alpha);
        dot(batch, x - 2, y - 1 + tip, WHITE, alpha);
        dot(batch, x + 2, y - 1 + tip, WHITE, alpha);
    }

    private void drawPalace(Batch batch, float alpha) {
        // Des fenêtres s'allument plus fort, une à la fois, ici et là.
        for (int i = 0; i < PALACE_WINDOWS.length; i++) {
            float glow = MathUtils.sin(time * 0.9f + i * 2.7f);
            if (glow < 0.8f) continue;
            float fade = alpha * (glow - 0.8f) / 0.2f;
            for (int dx = 0; dx < 3; dx++) {
                for (int dy = 0; dy < 4; dy++) dot(batch, PALACE_WINDOWS[i][0] + dx, PALACE_WINDOWS[i][1] + dy, WINDOW, fade);
            }
        }
        glints(batch, RINK_SPARKLES, WHITE, 2.5f, alpha);
        // La neige tombe doucement sur tout le palace.
        for (int i = 0; i < 40; i++) {
            float speed = 6f + (i % 5) * 1.5f;
            float y = (time * speed + i * 23f) % (MH + 4f) - 2f;
            float x = (i * 37f) % MW + 2f * MathUtils.sin(y / 6f + i);
            dot(batch, Math.round(x), Math.round(y), WHITE, alpha * 0.9f);
        }
    }

    private void drawMines(Batch batch, float alpha) {
        // Les lanternes vacillent.
        for (int i = 0; i < MINE_LANTERNS.length; i++) {
            float glow = 0.4f + 0.25f * MathUtils.sin(time * 6f + i * 2.1f) + 0.15f * MathUtils.sin(time * 17f + i);
            halo(batch, MINE_LANTERNS[i][0], MINE_LANTERNS[i][1], LAVA_HOT, alpha * glow);
        }
        // L'or brille : une étoile s'allume sur une pépite, puis sur une autre.
        for (int i = 0; i < MINE_NUGGETS.length; i++) {
            float glow = MathUtils.sin(time * 1.6f + i * 2.2f);
            if (glow > 0.75f) star(batch, MINE_NUGGETS[i][0], MINE_NUGGETS[i][1], WHITE, alpha * (glow - 0.75f) / 0.25f);
        }
        // La lave bouillonne : des bulles gonflent et éclatent à sa surface.
        for (int i = 0; i < 7; i++) {
            float life = (time * 0.7f + i * 0.29f) % 1f;
            int cycle = (int) (time * 0.7f + i * 0.29f);
            int x = Math.floorMod(i * 23 + cycle * 47, MW - 4) + 2;
            if (x > 82 && x < 89) continue; // le chemin
            int y = 90;
            if (life < 0.7f) {
                dot(batch, x, y, LAVA_HOT, alpha);
                if (life > 0.35f) { dot(batch, x - 1, y, GOLD, alpha); dot(batch, x + 1, y, GOLD, alpha); dot(batch, x, y - 1, GOLD, alpha); }
            } else {
                float fade = alpha * (1f - (life - 0.7f) / 0.3f);
                dot(batch, x - 2, y - 1, LAVA_HOT, fade);
                dot(batch, x + 2, y - 1, LAVA_HOT, fade);
                dot(batch, x, y - 3, LAVA_HOT, fade);
            }
        }
    }

    private void drawManor(Batch batch, float alpha) {
        // Les bougies vacillent derrière les fenêtres.
        for (int i = 0; i < MANOR_WINDOWS.length; i++) {
            int[] w = MANOR_WINDOWS[i];
            float flicker = 0.25f + 0.2f * MathUtils.sin(time * 7f + i * 1.3f) + 0.15f * MathUtils.sin(time * 19f + i * 2f);
            for (int dx = 0; dx < w[2]; dx++) {
                for (int dy = w[3] / 2; dy < w[3]; dy++) dot(batch, w[0] + dx, w[1] + dy, WINDOW, alpha * flicker);
            }
        }
        // Deux chauves-souris volent autour de la lune.
        bat(batch, 138 + 18 * MathUtils.cos(time * 0.9f), 18 + 5 * MathUtils.sin(time * 1.8f), alpha, 0f);
        bat(batch, 120 + 12 * MathUtils.cos(-time * 1.2f + 1f), 12 + 4 * MathUtils.sin(time * 2.1f), alpha, 1f);
        // Un feu follet erre entre les tombes.
        float wx = 26 + 16 * MathUtils.sin(time * 0.4f), wy = 68 + 3 * MathUtils.sin(time * 1.5f);
        float wispAlpha = alpha * (0.55f + 0.35f * MathUtils.sin(time * 3f));
        halo(batch, Math.round(wx), Math.round(wy), WISP, wispAlpha * 0.5f);
        dot(batch, Math.round(wx), Math.round(wy), WHITE, wispAlpha);
        // La brume glisse au ras du sol.
        for (int i = 0; i < 6; i++) {
            float x = (time * (4 + i) + i * 31f) % (MW + 30f) - 15f;
            int y = 86 + (i * 3) % 9;
            for (int k = 0; k < 10; k++) dot(batch, Math.round(x) + k, y, FOG, alpha * 0.18f * MathUtils.sin(k / 9f * MathUtils.PI));
        }
    }

    private void bat(Batch batch, float cx, float cy, float alpha, float phase) {
        int x = Math.round(cx), y = Math.round(cy);
        boolean up = MathUtils.sin(time * 12f + phase) > 0;
        dot(batch, x, y, BAT, alpha);
        dot(batch, x - 1, y, BAT, alpha);
        dot(batch, x + 1, y, BAT, alpha);
        dot(batch, x - 2, up ? y - 1 : y + 1, BAT, alpha);
        dot(batch, x + 2, up ? y - 1 : y + 1, BAT, alpha);
    }

    private void drawCasino(Batch batch, float alpha) {
        // Des bulles montent du fond et s'effacent en arrivant en haut.
        for (int i = 0; i < CASINO_BUBBLES.length; i++) {
            float rise = (time * CASINO_BUBBLES[i][1] + i * 19f) % 80f;
            int y = 78 - Math.round(rise);
            int x = CASINO_BUBBLES[i][0] + Math.round(1.5f * MathUtils.sin(rise / 5f + i));
            float fade = alpha * Math.min(1f, (80f - rise) / 20f);
            dot(batch, x, y, BUBBLE, fade);
            if (i % 3 == 0) dot(batch, x + 1, y + 4, BUBBLE, fade * 0.7f);
        }
        // Deux petits poissons traversent la salle, chacun dans un sens.
        fish(batch, (time * 12f) % (MW + 20f) - 10f, 36 + Math.round(MathUtils.sin(time * 2f)), 1, FISH[0], alpha);
        fish(batch, MW + 10f - (time * 9f + 70f) % (MW + 20f), 62 + Math.round(MathUtils.sin(time * 1.7f)), -1, FISH[1], alpha);
    }

    private void fish(Batch batch, float cx, int y, int dir, Color color, float alpha) {
        int x = Math.round(cx);
        dot(batch, x, y, color, alpha);
        dot(batch, x - dir, y, color, alpha);
        dot(batch, x - dir * 2, y, color, alpha);
        dot(batch, x - dir * 3, y - 1, color, alpha);
        dot(batch, x - dir * 3, y + 1, color, alpha);
    }

    private void drawTemple(Batch batch, float alpha) {
        twinkle(batch, TEMPLE_STARS, STAR, alpha);
        // Le soleil couchant rayonne : des rayons tournent lentement autour de lui.
        for (int ray = 0; ray < 7; ray++) {
            float angle = ray * MathUtils.PI / 6f + time * 0.3f;
            angle %= MathUtils.PI;
            float glow = 0.5f + 0.5f * MathUtils.sin(time * 2f + ray);
            for (int r = 10; r <= 12; r++) {
                dot(batch, Math.round(40 + r * MathUtils.cos(angle)), Math.round(25 - r * 0.8f * MathUtils.sin(angle)),
                    WINDOW, alpha * glow * (13 - r) / 3f);
            }
        }
        // Les torches flambent : des flammes qui dansent au-dessus de chaque vasque.
        for (int i = 0; i < TEMPLE_TORCHES.length; i++) {
            int x = TEMPLE_TORCHES[i][0], y = TEMPLE_TORCHES[i][1];
            for (int dx = 0; dx < 4; dx++) {
                float dance = MathUtils.sin(time * 9f + dx * 1.7f + i * 2.3f);
                int height = dance > 0.3f ? 3 : dance > -0.4f ? 2 : 1;
                for (int h = 1; h <= height; h++) dot(batch, x + dx, y - h, h == height ? LAVA_HOT : FLAME, alpha);
            }
        }
    }

    private void drawFair(Batch batch, float alpha) {
        twinkle(batch, FAIR_STARS, STAR, alpha);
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
        puffs(batch, 137f, 3f, 10f, -6f, 3, 0.35f, alpha);
        // L'oasis : des reflets qui s'allument et s'éteignent sur l'eau.
        glints(batch, OASIS_SPARKLES, SPARKLE, 3f, alpha);
    }

    /** Des étoiles qui scintillent, chacune à son rythme. */
    private void twinkle(Batch batch, int[][] stars, Color color, float alpha) {
        for (int i = 0; i < stars.length; i++) {
            float glow = 0.5f + 0.5f * MathUtils.sin(time * 2.2f + i * 1.7f);
            if (glow > 0.35f) dot(batch, stars[i][0], stars[i][1], color, glow * alpha);
        }
    }

    /** Des reflets qui s'allument et s'éteignent, ici et là. */
    private void glints(Batch batch, int[][] spots, Color color, float speed, float alpha) {
        for (int i = 0; i < spots.length; i++) {
            float glow = MathUtils.sin(time * speed + i * 2.3f);
            if (glow > 0.6f) dot(batch, spots[i][0], spots[i][1], color, alpha * (glow - 0.6f) / 0.4f);
        }
    }

    /** Un halo de lumière autour du pixel ({@code x}, {@code y}). */
    private void halo(Batch batch, int x, int y, Color color, float alpha) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int d = Math.abs(dx) + Math.abs(dy);
                if (d == 0 || d > 3) continue;
                dot(batch, x + dx, y + dy, color, alpha * (d == 1 ? 1f : 0.5f));
            }
        }
    }

    /** Une petite étoile à quatre branches. */
    private void star(Batch batch, int x, int y, Color color, float alpha) {
        dot(batch, x, y, color, alpha);
        dot(batch, x - 1, y, color, alpha * 0.6f);
        dot(batch, x + 1, y, color, alpha * 0.6f);
        dot(batch, x, y - 1, color, alpha * 0.6f);
        dot(batch, x, y + 1, color, alpha * 0.6f);
    }

    /**
     * Des bouffées de fumée qui partent de ({@code x}, {@code y}), dérivent de ({@code driftX}, {@code driftY})
     * pixels sur leur vie, grossissent et s'effacent.
     */
    private void puffs(Batch batch, float x, float y, float driftX, float driftY, int count, float speed, float alpha) {
        for (int puff = 0; puff < count; puff++) {
            float life = (time * speed + puff / (float) count) % 1f;
            float cx = x + life * driftX, cy = y + life * driftY;
            float radius = 1f + life * 1.5f;
            float fade = alpha * 0.7f * (1f - life);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (dx * dx + dy * dy <= radius * radius) dot(batch, Math.round(cx) + dx, Math.round(cy) + dy, SMOKE, fade);
                }
            }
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
