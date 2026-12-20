package fr.astratime.lucky.views;

import fr.astratime.lucky.input.InputHints;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import fr.astratime.lucky.animations.GlowBorder;
import fr.astratime.lucky.animations.MarqueeLights;
import fr.astratime.lucky.animations.RainbowBorder;
import fr.astratime.lucky.assets.TableTextures;
import fr.astratime.lucky.entities.Enemy;
import fr.astratime.lucky.entities.Player;
import fr.astratime.lucky.entities.SlotMachine;
import fr.astratime.lucky.entities.enemy.EnemySlotMachine;

import java.util.ArrayList;
import java.util.List;

/**
 * Table de casino, dans la zone de jeu : rebord en cuir garni d'une guirlande
 * d'ampoules en chenillard, feutre vert éclairé comme sous une lampe, et les
 * emplacements imprimés où se posent les éléments du joueur. De bas en haut :
 * le deck (à gauche) et la défausse (à droite) sur leur tapis, la machine à
 * sous (un rouleau par symbole), la rangée des cartes de la main
 * ({@link Player#MAX_HAND_SIZE} emplacements), puis un filet doré. Au-delà,
 * le côté de l'ennemi, en miroir et à la même taille : la rangée de ses
 * cartes ({@link Enemy#HAND_SIZE} emplacements) contre le filet, sa machine à
 * sous au-dessus, sa défausse (en haut à gauche) et son deck (en haut à
 * droite), et une place pour le croupier entre sa défausse et ses rouleaux. Lors d'un jackpot, les rouleaux du joueur
 * prennent une bordure arc-en-ciel animée.
 *
 * La table est assemblée à partir de pièces étirables ou répétées (et non
 * d'une seule image) : elle s'adapte à la taille de l'écran et reste alignée
 * avec les éléments posés dessus. Elle est la référence de cette géométrie :
 * la main, les symboles et les piles se placent aux positions qu'elle donne.
 */
public class TableView {

    // Table dans la zone de jeu
    private static final float SIDE_MARGIN  = 30f;
    private static final float BOTTOM       = 100f;  // sous la table : boutons et barre de vie du joueur
    private static final float TOP_MARGIN   = 80f;   // au-dessus : barre de vie de l'ennemi
    private static final float RAIL         = 48f;   // épaisseur du rebord
    private static final float FELT_OVERLAP = 3f;    // le feutre passe sous le rebord

    // Tapis du deck et de la défausse
    private static final float PILE_MARGIN     = 20f;  // entre le rebord et le tapis
    private static final float MAT_PAD         = 16f;  // entre le bord du tapis et la pile
    private static final float MAT_LABEL_SPACE = 50f;  // au-dessus de la pile, pour son nom
    private static final float PILE_STACK      = 9f;   // épaisseur de la pile (dos décalés)

    // Machine à sous et rangée de cartes
    private static final float REEL_BOTTOM_GAP = 24f;  // entre le rebord et la machine
    static final float REEL_FRAME_PAD  = 18f;  // carrosserie autour des rouleaux
    /** Teinte du cadre de la machine en surchauffe. */
    private static final Color OVERHEAT_TINT   = new Color(1f, 0.55f, 0.45f, 1f);
    private static final float HAND_GAP        = 40f;  // entre la machine et la rangée de cartes
    private static final float CARD_GAP        = 20f;  // entre deux cartes de la rangée
    private static final float SLOT_OUTLINE    = 4f;   // contour imprimé autour d'un emplacement
    private static final float SLOT_NUMBER_GAP = 1f;   // entre le contour d'un emplacement et son numéro

    // Séparation avec le côté adverse
    private static final float DIVIDER_GAP  = 60f;     // au-dessus de la rangée de cartes
    private static final float DIVIDER_SIDE = 60f;     // retrait du filet par rapport au rebord

    // Côté de l'ennemi : le reflet de celui du joueur, de l'autre côté du filet
    private static final float CROUPIER_GAP = 8f;      // entre la rangée de cartes de l'ennemi et le croupier

    private final PlayArea playArea;
    private final float    cardWidth;
    private final float    cardHeight;

    private final Group               group = new Group();
    private final Image               felt;
    private final Image               rail;
    private final Image               feltLight;
    private final MarqueeLights       lights;
    private final Image               dividerLine;
    private final Image               dividerEmblem;
    private final Image               deckMat;
    private final Image               discardMat;
    private final Image               reelFrame;
    /** Rouleaux de la machine du joueur affichés (4 avec la Machine en surchauffe). */
    private int                       playerReels = SlotMachine.SYMBOL_COUNT;
    private final List<Image>         reelCells    = new ArrayList<>();
    private final List<RainbowBorder> reelRainbows = new ArrayList<>();
    private final List<GlowBorder>    reelGlows    = new ArrayList<>();
    private final List<Image>         cardSlots    = new ArrayList<>();
    /** Numéro imprimé sous chaque emplacement de la main : la touche (1 à 8) qui joue sa carte. */
    private final List<Label>         slotNumbers  = new ArrayList<>();
    private final Image               enemyReelFrame;
    private final List<Image>         enemyReelCells = new ArrayList<>();
    /** Rouleaux de l'ennemi affichés (3, sauf la Machine Originelle). */
    private int                       enemyReels = EnemySlotMachine.SYMBOL_COUNT;
    private final List<Image>         enemyCardSlots = new ArrayList<>();
    private final Image               enemyDeckMat;
    private final Image               enemyDiscardMat;

    public TableView(PlayArea playArea, TableTextures textures, float cardWidth, float cardHeight) {
        this.playArea   = playArea;
        this.cardWidth  = cardWidth;
        this.cardHeight = cardHeight;
        group.setTouchable(Touchable.disabled); // décor : laisse passer les clics

        felt          = add(new Image(textures.feltDrawable()));
        feltLight     = add(new Image(new TextureRegionDrawable(new TextureRegion(textures.feltLight))));
        dividerLine   = add(new Image(new TextureRegionDrawable(new TextureRegion(textures.feltLine))));
        dividerEmblem = add(new Image(new TextureRegionDrawable(new TextureRegion(textures.feltEmblem))));
        for (int i = 0; i < Player.MAX_HAND_SIZE; i++) {
            cardSlots.add(add(new Image(textures.cardSlotDrawable())));
        }
        deckMat    = add(new Image(textures.pileMatDrawable()));
        discardMat = add(new Image(textures.pileMatDrawable()));
        enemyDeckMat    = add(new Image(textures.pileMatDrawable()));
        enemyDiscardMat = add(new Image(textures.pileMatDrawable()));
        for (int i = 0; i < Enemy.HAND_SIZE; i++) {
            enemyCardSlots.add(add(new Image(textures.cardSlotDrawable())));
        }
        enemyReelFrame = add(new Image(textures.reelFrameDrawable()));
        for (int i = 0; i < EnemySlotMachine.MAX_SYMBOL_COUNT; i++) {
            enemyReelCells.add(add(new Image(textures.reelCellDrawable())));
        }
        reelFrame  = add(new Image(textures.reelFrameDrawable()));
        for (int i = 0; i < SlotMachine.MAX_SYMBOL_COUNT; i++) {
            reelCells.add(add(new Image(textures.reelCellDrawable())));
        }
        for (int i = 0; i < SlotMachine.MAX_SYMBOL_COUNT; i++) {
            RainbowBorder rainbow = new RainbowBorder(new TextureRegion(textures.pixel));
            rainbow.setVisible(false);
            group.addActor(rainbow);
            reelRainbows.add(rainbow);
            GlowBorder glow = new GlowBorder(new TextureRegion(textures.pixel), Color.WHITE);
            group.addActor(glow);
            reelGlows.add(glow);
        }
        rail = add(new Image(textures.railDrawable())); // par-dessus le bord du feutre
        lights = new MarqueeLights(textures.bulbs, textures.bulbGlow);
        group.addActor(lights); // sur le rebord
        layout();
    }

    /**
     * Imprime sous chaque emplacement de la main son numéro, la touche 1 à 8 qui joue la
     * carte posée dessus.
     */
    public void showSlotNumbers(BitmapFont font) {
        if (!slotNumbers.isEmpty()) return;
        Label.LabelStyle style = new Label.LabelStyle(font, new Color(0.96f, 0.82f, 0.45f, 0.8f));
        for (int i = 0; i < Player.MAX_HAND_SIZE; i++) {
            Label number = new Label(String.valueOf(i + 1), style);
            number.setTouchable(Touchable.disabled);
            number.pack();
            // Touches 1 à 8 : inutiles à la manette, cachées tant qu'elle sert (Steam Deck).
            number.addAction(com.badlogic.gdx.scenes.scene2d.actions.Actions.forever(
                com.badlogic.gdx.scenes.scene2d.actions.Actions.run(() -> number.setVisible(!InputHints.isPad()))));
            group.addActorAfter(cardSlots.get(i), number);
            slotNumbers.add(number);
        }
        layout();
    }

    private Image add(Image image) {
        group.addActor(image);
        return image;
    }

    /** @return la table, à ajouter au Stage avant tout ce qui se pose dessus. */
    public Group getActor() { return group; }

    /** Redimensionne la table et replace ses emplacements (après un redimensionnement). */
    public void layout() {
        float x = getX();
        float width = playArea.getWidth() - SIDE_MARGIN * 2;
        float height = playArea.getHeight() - BOTTOM - TOP_MARGIN;
        rail.setBounds(x, BOTTOM, width, height);
        felt.setBounds(x + RAIL - FELT_OVERLAP, BOTTOM + RAIL - FELT_OVERLAP,
            width - (RAIL - FELT_OVERLAP) * 2, height - (RAIL - FELT_OVERLAP) * 2);
        feltLight.setBounds(felt.getX(), felt.getY(), felt.getWidth(), felt.getHeight());
        lights.setBounds(x + RAIL / 2f, BOTTOM + RAIL / 2f, width - RAIL, height - RAIL);

        float matWidth  = cardWidth + PILE_STACK + MAT_PAD * 2;
        float matHeight = MAT_PAD + cardHeight + PILE_STACK + MAT_LABEL_SPACE;
        deckMat.setBounds(getDeckX() - MAT_PAD, getPilesY() - MAT_PAD, matWidth, matHeight);
        discardMat.setBounds(2 * playArea.getCenterX() - deckMat.getX() - matWidth, deckMat.getY(),
            matWidth, matHeight);

        layoutPlayerReels();

        for (int i = 0; i < cardSlots.size(); i++) {
            cardSlots.get(i).setBounds(getHandSlotX(i) - SLOT_OUTLINE, getHandRowY() - SLOT_OUTLINE,
                cardWidth + SLOT_OUTLINE * 2, cardHeight + SLOT_OUTLINE * 2);
        }
        for (int i = 0; i < slotNumbers.size(); i++) { // sous l'emplacement, dans l'espace qui le sépare de la machine
            Label number = slotNumbers.get(i);
            number.setPosition(getHandSlotX(i) + (cardWidth - number.getWidth()) / 2f,
                getHandRowY() - SLOT_OUTLINE - number.getHeight() - SLOT_NUMBER_GAP);
        }

        float dividerY = getDividerY();
        float lineX    = x + RAIL + DIVIDER_SIDE;
        dividerLine.setBounds(lineX, dividerY - dividerLine.getPrefHeight() / 2f,
            width - (RAIL + DIVIDER_SIDE) * 2, dividerLine.getPrefHeight());
        dividerEmblem.setBounds(playArea.getCenterX() - dividerEmblem.getPrefWidth() / 2f,
            dividerY - dividerEmblem.getPrefHeight() / 2f,
            dividerEmblem.getPrefWidth(), dividerEmblem.getPrefHeight());

        // Côté de l'ennemi : mêmes tailles que celui du joueur, en miroir.
        for (int i = 0; i < enemyCardSlots.size(); i++) {
            enemyCardSlots.get(i).setBounds(getEnemyCardSlotX(i) - SLOT_OUTLINE, getEnemyCardRowY() - SLOT_OUTLINE,
                cardWidth + SLOT_OUTLINE * 2, cardHeight + SLOT_OUTLINE * 2);
        }
        enemyReelFrame.setBounds(getReelRowX() - REEL_FRAME_PAD, getEnemyReelRowY() - REEL_FRAME_PAD,
            reelRowWidth() + REEL_FRAME_PAD * 2, SlotView.CELL_HEIGHT + REEL_FRAME_PAD * 2);
        for (int i = 0; i < enemyReelCells.size(); i++) {
            enemyReelCells.get(i).setBounds(getReelRowX() + i * getEnemyCellWidth(), getEnemyReelRowY(),
                getEnemyCellWidth(), SlotView.CELL_HEIGHT);
            enemyReelCells.get(i).setVisible(i < enemyReels);
        }
        enemyDiscardMat.setBounds(getEnemyDiscardX() - MAT_PAD, getEnemyPilesY() - MAT_PAD, matWidth, matHeight);
        enemyDeckMat.setBounds(getEnemyDeckX() - MAT_PAD, getEnemyPilesY() - MAT_PAD, matWidth, matHeight);
    }

    /**
     * Rouleaux de l'ennemi : {@code count} cases dans la même largeur que ses
     * trois habituels (la Machine Originelle en a cinq, puis six, plus étroits).
     */
    public void setEnemyReelCount(int count) {
        if (count == enemyReels) return;
        enemyReels = count;
        layout();
    }

    /** @return la largeur d'une case des rouleaux de l'ennemi. */
    public float getEnemyCellWidth() { return reelRowWidth() / enemyReels; }

    /** @return l'ordonnée (Stage) du filet qui sépare le côté du joueur de celui de l'ennemi. */
    public float getDividerY() { return getHandRowY() + cardHeight + DIVIDER_GAP; }

    /** @return l'ordonnée (Stage) du bas de la rangée de cartes de l'ennemi, contre le filet. */
    public float getEnemyCardRowY() { return getDividerY() + DIVIDER_GAP; }

    /** @return l'abscisse (Stage) de l'emplacement de carte {@code slot} de l'ennemi (0 à gauche). */
    public float getEnemyCardSlotX(int slot) { return getHandSlotX(slot); }

    /**
     * @return l'abscisse (Stage) de la carte {@code slot} d'une main de {@code count} cartes :
     *         au-delà de {@link Enemy#HAND_SIZE} (le Kraken : 8 bras + sa carte propre), les
     *         cartes se resserrent pour tenir entre le premier et le dernier emplacement
     */
    public float getEnemyCardSlotX(int slot, int count) {
        if (count <= Enemy.HAND_SIZE) return getEnemyCardSlotX(slot);
        float first = getEnemyCardSlotX(0);
        float last  = getEnemyCardSlotX(Enemy.HAND_SIZE - 1);
        return first + slot * (last - first) / (count - 1);
    }

    /** @return l'ordonnée (Stage) du bas des rouleaux de l'ennemi, au-dessus de ses cartes. */
    public float getEnemyReelRowY() {
        return getEnemyCardRowY() + cardHeight + HAND_GAP + REEL_FRAME_PAD;
    }

    /** @return l'ordonnée (Stage) du bas du deck et de la défausse de l'ennemi, en haut de la table. */
    public float getEnemyPilesY() {
        float tableTop = BOTTOM + playArea.getHeight() - BOTTOM - TOP_MARGIN;
        float matHeight = MAT_PAD + cardHeight + PILE_STACK + MAT_LABEL_SPACE;
        return tableTop - RAIL - PILE_MARGIN - matHeight + MAT_PAD;
    }

    /** @return l'abscisse (Stage) de la défausse de l'ennemi, en haut à gauche (au-dessus du deck du joueur). */
    public float getEnemyDiscardX() { return getDeckX(); }

    /** @return l'abscisse (Stage) du deck de l'ennemi, en haut à droite (au-dessus de la défausse du joueur). */
    public float getEnemyDeckX() {
        return 2 * playArea.getCenterX() - getDeckX() - cardWidth - PILE_STACK;
    }

    /** @return l'abscisse (Stage) du centre de la place du croupier, entre sa défausse et ses rouleaux. */
    public float getEnemyCharacterCenterX() {
        float left  = getEnemyDiscardX() - MAT_PAD + cardWidth + PILE_STACK + MAT_PAD * 2;
        float right = getReelRowX() - REEL_FRAME_PAD;
        return (left + right) / 2f;
    }

    /** @return l'ordonnée (Stage) du bas du croupier, juste au-dessus de la rangée de cartes de l'ennemi. */
    public float getEnemyCharacterY() { return getEnemyCardRowY() + cardHeight + CROUPIER_GAP; }

    /** Place la machine du joueur : son cadre et ses {@link #playerReels} rouleaux, centrés. */
    private void layoutPlayerReels() {
        float rowX = getPlayerReelRowX();
        reelFrame.setBounds(rowX - REEL_FRAME_PAD, getReelRowY() - REEL_FRAME_PAD,
            playerReels * SlotView.CELL_WIDTH + REEL_FRAME_PAD * 2, SlotView.CELL_HEIGHT + REEL_FRAME_PAD * 2);
        for (int i = 0; i < reelCells.size(); i++) {
            boolean shown = i < playerReels;
            reelCells.get(i).setVisible(shown);
            reelCells.get(i).setBounds(rowX + i * SlotView.CELL_WIDTH, getReelRowY(),
                SlotView.CELL_WIDTH, SlotView.CELL_HEIGHT);
            reelRainbows.get(i).setBounds(reelCells.get(i).getX(), reelCells.get(i).getY(),
                SlotView.CELL_WIDTH, SlotView.CELL_HEIGHT);
            reelGlows.get(i).setBounds(reelCells.get(i).getX(), reelCells.get(i).getY(),
                SlotView.CELL_WIDTH, SlotView.CELL_HEIGHT);
            if (!shown) {
                reelRainbows.get(i).setVisible(false);
                clearReelHighlight(i);
            }
        }
    }

    /**
     * Machine du joueur à {@code count} rouleaux (4 avec la Machine en
     * surchauffe : la machine s'élargit et son cadre rougit), toujours centrée.
     */
    public void setPlayerReelCount(int count) {
        playerReels = count;
        reelFrame.setColor(count > SlotMachine.SYMBOL_COUNT ? OVERHEAT_TINT : Color.WHITE);
        layoutPlayerReels();
    }

    /** @return le nombre de rouleaux de la machine du joueur affichés. */
    public int getPlayerReelCount() { return playerReels; }

    /** @return l'abscisse (Stage) du premier rouleau de la machine du joueur. */
    public float getPlayerReelRowX() { return playArea.getCenterX() - playerReels * SlotView.CELL_WIDTH / 2f; }

    /** @return l'abscisse (Stage) du bord droit des rouleaux du joueur. */
    public float getPlayerReelsRight() { return getPlayerReelRowX() + playerReels * SlotView.CELL_WIDTH; }

    /** @return la largeur d'une carte posée sur la table (des deux côtés). */
    public float getCardWidth()  { return cardWidth; }
    /** @return la hauteur d'une carte posée sur la table (des deux côtés). */
    public float getCardHeight() { return cardHeight; }

    /** @return l'ordonnée (Stage) du haut du feutre, sous le rebord. */
    public float getFeltTop() { return felt.getY() + felt.getHeight(); }

    /** @return les cases des rouleaux du joueur, ensemble (vitre de sa machine en vue de face). */
    public Rectangle getPlayerReelWindow() {
        return new Rectangle(getPlayerReelRowX(), getReelRowY(), playerReels * SlotView.CELL_WIDTH, SlotView.CELL_HEIGHT);
    }

    /** @return les cases des rouleaux de l'ennemi, ensemble. */
    public Rectangle getEnemyReelWindow() {
        return new Rectangle(getReelRowX(), getEnemyReelRowY(), reelRowWidth(), SlotView.CELL_HEIGHT);
    }

    /** @return le nombre de rouleaux affichés de l'ennemi. */
    public int getEnemyReelCount() { return enemyReels; }

    /** @return le rectangle de la table (rebord compris), dans le Stage. */
    public Rectangle getBounds() {
        return new Rectangle(rail.getX(), rail.getY(), rail.getWidth(), rail.getHeight());
    }

    /**
     * Redessine le rebord et le feutre (vue de face, voir {@link ProjectedLayer}) :
     * le calque s'en sert pour rendre opaque tout le dessus de la table.
     */
    public void drawOpaqueMask(Batch batch) {
        rail.draw(batch, 1f);
        felt.draw(batch, 1f);
    }

    /** Mode fête des ampoules du rebord (jackpot, victoire) : elles clignotent toutes, ou reprennent le chenillard. */
    public void setLightsParty(boolean party) {
        lights.setParty(party);
    }

    /** Affiche (jackpot) ou cache la bordure arc-en-ciel animée autour des rouleaux. */
    public void setReelsRainbow(boolean shown) {
        for (int i = 0; i < reelRainbows.size(); i++) reelRainbows.get(i).setVisible(shown && i < playerReels);
    }

    /**
     * Entoure le rouleau {@code reel} d'un contour lumineux de {@code color}, qui
     * pulse à {@code pulseSpeed} radians par seconde (suspense, paire).
     *
     * @param duration durée avant qu'il s'éteigne seul, en secondes (0 : jusqu'à {@link #clearReelHighlight})
     */
    public void highlightReel(int reel, Color color, float pulseSpeed, float duration) {
        GlowBorder glow = reelGlows.get(reel);
        glow.clearActions();
        glow.setGlow(color, pulseSpeed);
        glow.setVisible(true);
        if (duration > 0f) glow.addAction(Actions.delay(duration, Actions.visible(false)));
    }

    /** Éteint le contour lumineux du rouleau {@code reel}. */
    public void clearReelHighlight(int reel) {
        reelGlows.get(reel).clearActions();
        reelGlows.get(reel).setVisible(false);
    }

    /** @return l'abscisse (Stage) du deck, posé sur son tapis à gauche ; la défausse est son symétrique. */
    public float getDeckX() { return getX() + RAIL + PILE_MARGIN + MAT_PAD; }

    /** @return l'ordonnée (Stage) du bas du deck et de la défausse. */
    public float getPilesY() { return BOTTOM + RAIL + PILE_MARGIN + MAT_PAD; }

    /** @return l'abscisse (Stage) du premier rouleau de la machine à sous de l'ennemi (3 rouleaux, comme celle du joueur d'habitude). */
    public float getReelRowX() { return playArea.getCenterX() - reelRowWidth() / 2f; }

    /** @return l'ordonnée (Stage) du bas des rouleaux. */
    public float getReelRowY() { return BOTTOM + RAIL + REEL_BOTTOM_GAP + REEL_FRAME_PAD; }

    /** @return l'ordonnée (Stage) du bas de la rangée de cartes. */
    public float getHandRowY() {
        return getReelRowY() + SlotView.CELL_HEIGHT + REEL_FRAME_PAD + HAND_GAP;
    }

    /** @return l'abscisse (Stage) de l'emplacement de carte {@code slot} (0 à gauche). */
    public float getHandSlotX(int slot) {
        int   slots    = Player.MAX_HAND_SIZE;
        float rowWidth = slots * cardWidth + (slots - 1) * CARD_GAP;
        return playArea.getCenterX() - rowWidth / 2f + slot * (cardWidth + CARD_GAP);
    }

    private float getX() { return playArea.getX() + SIDE_MARGIN; }

    private static float reelRowWidth() { return SlotMachine.SYMBOL_COUNT * SlotView.CELL_WIDTH; }
}
