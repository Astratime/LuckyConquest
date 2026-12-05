package fr.astratime.lucky.views;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import fr.astratime.lucky.animations.CardDealAnimator;
import fr.astratime.lucky.animations.CardDiscardAnimator;
import fr.astratime.lucky.assets.CardTextures;
import fr.astratime.lucky.settings.VisualSettings;
import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.DrawResult;
import fr.astratime.lucky.entities.Player;
import fr.astratime.lucky.i18n.Lang;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.HashSet;
import java.util.Set;

/**
 * La main du joueur : une rangée de cartes centrée, positionnée à la main (et
 * non via une Table) pour pouvoir animer le réagencement quand des cartes sont
 * piochées pendant le tour. Gère aussi les animations de distribution (depuis
 * le deck) et de défausse (vers la défausse), et signale les cartes cliquées.
 */
public class HandView {

    /** Appelé quand le joueur clique sur une carte de la main. */
    public interface CardClickListener {
        /**
         * La carte vient de quitter la main : à l'écouteur de l'animer (voir {@link #slam}).
         *
         * @param card       carte cliquée
         * @param image      image de la carte, déjà retirée de la main (plus cliquable)
         * @param cardCenter centre de la carte (coordonnées du Stage), avant son retrait de la main
         * @param clickPos   point cliqué (coordonnées du Stage)
         */
        void onCardClicked(Card card, CardImage image, Vector2 cardCenter, Vector2 clickPos);
    }

    /** Appelé quand le joueur clique sur une carte qui ne peut pas être jouée (voir {@link #setBlockedReason}). */
    public interface CardRefusedListener {
        /**
         * @param card       carte refusée, restée dans la main
         * @param reason     pourquoi elle ne peut pas être jouée
         * @param cardCenter centre de la carte (coordonnées du Stage)
         */
        void onCardRefused(Card card, String reason, Vector2 cardCenter);
    }

    private static final float MOVE_DURATION = 0.25f;
    private static final float TOOLTIP_GAP   = 5f;
    // Carte jouée : elle grossit, puis se tasse en s'effaçant.
    private static final float SLAM_SCALE     = 1.3f;
    private static final float SLAM_END_SCALE = 0.85f;
    private static final float SLAM_GROW      = 0.07f;
    private static final float SLAM_FADE      = 0.16f;
    /** Teinte des cartes quand la main est bloquée (Bingo), ou d'une carte qui ne peut pas être jouée. */
    private static final float LOCKED_TINT    = 0.45f;
    /** Image du dos des cartes, montrée à la place des cartes d'une main cachée (Aveuglement). */
    private String backPath = "cards/light/BACK.png";

    /** Infobulle de la carte : son nom et sa description, suivis de la raison si elle ne peut pas être jouée. */
    private void showTooltip(CardImage cardImage) {
        if (hiddenImages.contains(cardImage)) { // Aveuglement : la carte reste un mystère
            Vector2 pos = cardImage.localToStageCoordinates(new Vector2(0, cardHeight + TOOLTIP_GAP));
            tooltip.show(Lang.t("Carte cachée"), Lang.t("Aveuglement : tu joues sans savoir laquelle."), pos.x, pos.y);
            return;
        }
        Card card = cardOf.get(cardImage);
        String reason = blockedReason.apply(card);
        String text = reason == null ? card.getDescription() : card.getDescription() + "\n\n" + reason;
        int key = slotOf(cardImage) + 1;
        if (key >= 1) text += "\n" + Lang.f("Touche {0}.", key);
        Vector2 pos = cardImage.localToStageCoordinates(new Vector2(0, cardHeight + TOOLTIP_GAP));
        tooltip.show(card.getName(), text, pos.x, pos.y);
    }

    /** Refus d'une carte : elle tremble sur place. */
    private static final float REFUSE_SHAKE   = 8f;
    /** Taille d'une carte qui vient de changer de couleur, avant de revenir à la normale. */
    private static final float RECOLOR_POP    = 1.25f;

    private final TableView           table;
    private final float               cardWidth;
    private final float               cardHeight;
    private final CardTextures        cardTextures;
    private final Tooltip             tooltip;
    private final Sound               hoverSound;
    private final PilesView           piles;
    private final Supplier<Player> player;
    private final CardDealAnimator    dealAnimator;
    private final CardDiscardAnimator discardAnimator;
    private final CardClickListener   clickListener;

    private final Group       group  = new Group();
    /** Images des cartes de la main (non jouées), dans l'ordre d'affichage (de gauche à droite). */
    private final List<Image> images = new ArrayList<>();
    /**
     * Emplacement de la table (0 à gauche) de chaque carte de la main. Une carte garde son
     * emplacement jusqu'à ce qu'elle quitte la main : jouer une carte ne déplace pas les
     * autres, si bien que la touche de chaque emplacement (1 à 8) désigne toujours la même carte.
     */
    private final Map<Image, Integer> slotOf = new HashMap<>();
    /** Appelé au clic droit sur une carte : afficher sa fiche. */
    private Consumer<Card> onInspect;

    /** Carte représentée par chaque image de la main (elle peut changer : Arc-en-ciel). */
    private final Map<Image, Card> cardOf = new HashMap<>();
    /** Pourquoi une carte ne peut pas être jouée en ce moment ({@code null} : elle le peut). */
    private Function<Card, String> blockedReason = card -> null;
    private CardRefusedListener    refusedListener;
    /** Prévenu au survol d'une carte jouable de la main (la carte), puis à sa sortie ou quand elle est jouée ({@code null}). */
    private java.util.function.Consumer<Card> hoverListener;
    private boolean                locked;
    /** Cartes à montrer face cachée quand elles arrivent dans la main (Aveuglement de l'ennemi). */
    private Set<Card>    toHide = Set.of();
    /** @param path image du dos des cartes du joueur (cosmétique « Dos de cartes »), pour une main cachée. */
    public void setBackPath(String path) {
        backPath = path;
    }

    /** Images de la main montrées face cachée. */
    private final Set<Image> hiddenImages = new HashSet<>();
    private final VisualSettings visualSettings = new VisualSettings();

    public HandView(TableView table, float cardWidth, float cardHeight, CardTextures cardTextures, Tooltip tooltip,
             Sound hoverSound, PilesView piles, Supplier<Player> player,
             CardDealAnimator dealAnimator, CardDiscardAnimator discardAnimator, CardClickListener clickListener) {
        this.table           = table;
        this.cardWidth       = cardWidth;
        this.cardHeight      = cardHeight;
        this.cardTextures    = cardTextures;
        this.tooltip         = tooltip;
        this.hoverSound      = hoverSound;
        this.piles           = piles;
        this.player          = player;
        this.dealAnimator    = dealAnimator;
        this.discardAnimator = discardAnimator;
        this.clickListener   = clickListener;
    }

    /** @param onInspect appelé au clic droit sur une carte de la main (afficher sa fiche) */
    public void setOnInspect(Consumer<Card> onInspect) { this.onInspect = onInspect; }

    /** @return le groupe contenant les cartes de la main, à ajouter au Stage. */
    public Group getActor() { return group; }

    /**
     * Ajoute à la main les cartes piochées : chacune est placée (invisible) à sa
     * position finale, les cartes déjà présentes glissent pour recentrer la
     * rangée, puis l'animation de distribution les révèle depuis le deck. Les
     * cartes piochées sans place dans la main partent du deck vers la défausse.
     */
    public void deal(DrawResult drawResult) {
        piles.refresh(player.get()); // le deck a déjà perdu les cartes piochées

        List<Image> newImages = new ArrayList<>();
        for (Card card : drawResult.getAddedToHand()) {
            CardImage cardImage = createImage(card);
            cardImage.setVisible(false); // révélée seulement à la fin de son animation de distribution
            newImages.add(cardImage);
        }
        assignSlots(newImages);
        layout(true);
        refreshBlocked();
        dealAnimator.deal(newImages, piles.deck().getTopX(), piles.deck().getTopY());

        int overflow = drawResult.getDiscarded().size();
        if (overflow > 0) {
            piles.addInFlight(overflow);
            piles.refresh(player.get());
            discardAnimator.discardFromDeck(overflow,
                piles.deck().getTopX(), piles.deck().getTopY(),
                piles.discard().getTopX(), piles.discard().getTopY(),
                newImages.size() * CardDealAnimator.DEAL_STAGGER_DELAY, // après la distribution des cartes gardées
                this::onCardLandedInDiscard);
        }
    }

    /**
     * Aveuglement : ces cartes, quand elles sont distribuées, arrivent face
     * cachée (une par Aveuglement). Une carte cachée se joue sans qu'on sache laquelle.
     */
    public void setHidden(Set<Card> cards) { this.toHide = cards; }

    /**
     * Joue {@code card} d'office (Chant de l'ennemi), comme si le joueur avait
     * cliqué dessus.
     *
     * @return {@code false} si elle n'est pas dans la main affichée
     */
    public boolean forcePlay(Card card) {
        for (Image image : new ArrayList<>(images)) {
            if (cardOf.get(image) != card || !(image instanceof CardImage cardImage)) continue;
            Vector2 cardCenter = cardImage.localToStageCoordinates(new Vector2(cardWidth / 2f, cardHeight / 2f));
            cardOf.remove(cardImage);
            images.remove(cardImage);
            slotOf.remove(cardImage);
            hiddenImages.remove(cardImage);
            detach(cardImage);
            tooltip.hide();
            clickListener.onCardClicked(card, cardImage, cardCenter, cardCenter);
            return true;
        }
        return false;
    }

    /** Crée l'image de {@code card} et l'ajoute à la main (à la fin de la rangée). */
    private CardImage createImage(Card card) {
        boolean hidden = toHide.contains(card);
        Texture face = hidden ? cardTextures.get(backPath) : cardTextures.get(card);
        CardImage cardImage = new CardImage(new TextureRegionDrawable(new TextureRegion(face)));
        cardImage.setFoil(!hidden && foil(card));
        if (hidden) hiddenImages.add(cardImage);
        cardImage.setSize(cardWidth, cardHeight);
        addListeners(cardImage);
        cardOf.put(cardImage, card);
        group.addActor(cardImage);
        images.add(cardImage);
        return cardImage;
    }

    /** @return true si {@code card} porte le reflet arc-en-ciel (carte spéciale dans sa nouvelle illustration, effets normaux). */
    private boolean foil(Card card) {
        return CardTextures.isFullArt(card) && !visualSettings.isReducedEffects();
    }

    /** @return le centre (Stage) de l'image de {@code card} dans la main, ou {@code null} si elle n'y est pas. */
    public Vector2 centerOf(Card card) {
        for (Image image : images) {
            if (cardOf.get(image) == card) {
                return image.localToStageCoordinates(new Vector2(cardWidth / 2f, cardHeight / 2f));
            }
        }
        return null;
    }

    /**
     * @return le rectangle (Stage) qui réunit, sur la rangée de la main, les
     *         cartes pour lesquelles {@code which} est vrai (le guide du tutoriel
     *         les éclaire), ou {@code null} s'il n'y en a aucune
     */
    public Rectangle boundsOf(Predicate<Card> which) {
        Rectangle bounds = null;
        for (Image image : images) {
            if (!which.test(cardOf.get(image))) continue;
            // La rangée, pas la carte levée au survol : le trou ne bouge pas sous la souris.
            Vector2 corner = group.localToStageCoordinates(new Vector2(image.getX(), table.getHandRowY()));
            Rectangle card = new Rectangle(corner.x, corner.y, cardWidth, cardHeight);
            bounds = bounds == null ? card : bounds.merge(card);
        }
        return bounds;
    }

    /** {@code before} change d'apparence et devient {@code after} (même place), avec un petit rebond. */
    public void recolor(Card before, Card after) {
        for (Image image : images) {
            if (cardOf.get(image) != before) continue;
            if (!hiddenImages.contains(image)) { // une carte cachée le reste
                image.setDrawable(new TextureRegionDrawable(new TextureRegion(cardTextures.get(after))));
                if (image instanceof CardImage cardImage) cardImage.setFoil(foil(after));
            }
            cardOf.put(image, after);
            image.setScale(RECOLOR_POP); // la carte se rétablit d'elle-même à sa taille (voir CardImage)
            return;
        }
    }

    /**
     * Fait apparaître {@code card} sur un emplacement libre de la table : elle
     * surgit de rien pendant que la rangée se recentre.
     *
     * @return le centre (Stage) de son emplacement
     */
    public Vector2 conjure(Card card) {
        Set<Card> wasHidden = toHide;
        toHide = Set.of(); // une carte qui surgit (achat, Arc-en-ciel) se voit, même sous l'Aveuglement
        CardImage cardImage = createImage(card);
        toHide = wasHidden;
        assignSlots(List.of(cardImage));
        cardImage.setVisible(false); // placée directement sur son emplacement, sans glisser
        layout(true);
        cardImage.setVisible(true);
        cardImage.setScale(0f); // grandit jusqu'à sa taille (voir CardImage)
        return cardImage.localToStageCoordinates(new Vector2(cardWidth / 2f, cardHeight / 2f));
    }

    /** Fin de tour : les cartes restées sur la table se retournent puis glissent jusqu'à la défausse. */
    public void discardAll() {
        dealAnimator.cancel(); // révèle d'un coup les cartes encore en cours de distribution
        tooltip.hide();
        piles.addInFlight(images.size());
        piles.refresh(player.get());
        discardAnimator.discardFromTable(new ArrayList<>(images),
            piles.discard().getTopX(), piles.discard().getTopY(), this::onCardLandedInDiscard);
        images.clear();
        slotOf.clear();
        cardOf.clear();
        hiddenImages.clear();
        toHide = Set.of();
    }

    /**
     * Retire toutes les cartes de la main affichée, sans rien défausser, et
     * interrompt leur distribution. Les cartes déjà en vol vers la défausse
     * finissent leur trajet (elles doivent y être comptées à leur arrivée).
     */
    public void clear() {
        dealAnimator.cancel();
        images.clear();
        slotOf.clear();
        cardOf.clear();
        hiddenImages.clear();
        toHide = Set.of();
        group.clearChildren();
    }

    /** Nouveau combat : retire la main et interrompt toutes les animations, y compris vers la défausse. */
    public void reset() {
        discardAnimator.cancel();
        clear();
    }

    /**
     * Donne un emplacement libre à chacune des cartes qui arrivent dans la main. Sur une
     * table vide, elles sont centrées dans la rangée (une main impaire est décalée d'un
     * demi-emplacement vers la gauche) ; sinon chacune prend l'emplacement libre le plus
     * proche du centre. Les cartes déjà posées ne bougent pas.
     */
    private void assignSlots(List<? extends Image> arriving) {
        boolean[] taken = new boolean[Player.MAX_HAND_SIZE];
        for (Map.Entry<Image, Integer> e : slotOf.entrySet()) {
            if (!arriving.contains(e.getKey())) taken[e.getValue()] = true;
        }
        List<Integer> free = freeSlots(taken, arriving.size());
        for (int i = 0; i < arriving.size(); i++) {
            if (i < free.size()) slotOf.put(arriving.get(i), free.get(i));
        }
        images.sort(java.util.Comparator.comparingInt(image -> slotOf.getOrDefault(image, Player.MAX_HAND_SIZE)));
    }

    /**
     * @param taken emplacements déjà occupés
     * @param count nombre de cartes à poser
     * @return les emplacements où poser {@code count} cartes, de gauche à droite : un bloc
     *         centré si la rangée est vide, sinon les emplacements libres les plus proches du centre
     */
    static List<Integer> freeSlots(boolean[] taken, int count) {
        int slots = taken.length;
        boolean empty = true;
        for (boolean t : taken) empty &= !t;
        List<Integer> result = new ArrayList<>();
        if (empty) {
            int first = Math.max(0, (slots - count) / 2);
            for (int i = first; i < Math.min(slots, first + count); i++) result.add(i);
            return result;
        }
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < slots; i++) if (!taken[i]) free.add(i);
        // le plus près du centre d'abord (à égalité, celui de gauche)
        free.sort(java.util.Comparator.comparingDouble((Integer i) -> Math.abs(i + 0.5 - slots / 2.0)).thenComparingInt(i -> i));
        result.addAll(free.subList(0, Math.min(count, free.size())));
        result.sort(null);
        return result;
    }

    /** @return l'emplacement (0 à gauche) de cette carte de la main, ou -1. */
    private int slotOf(Image image) {
        Integer slot = slotOf.get(image);
        return slot == null ? -1 : slot;
    }

    /**
     * Pose chaque carte de la main sur son emplacement de la table. Avec {@code animate},
     * les cartes déjà révélées glissent vers leur place ; les autres (en cours de
     * distribution) y sont placées directement.
     */
    public void layout(boolean animate) {
        int count     = images.size();
        float y       = table.getHandRowY();

        for (int i = 0; i < count; i++) {
            Image cardImage = images.get(i);
            int slot = slotOf(cardImage);
            float x = table.getHandSlotX(slot >= 0 ? slot : i);
            cardImage.clearActions();
            if (animate && cardImage.isVisible()) {
                cardImage.addAction(Actions.moveTo(x, y, MOVE_DURATION, Interpolation.pow2Out));
            } else {
                cardImage.setPosition(x, y);
            }
        }
    }

    private void onCardLandedInDiscard() {
        piles.onCardLanded();
        piles.refresh(player.get());
    }

    /**
     * Attache à une image de carte : au survol, sa levée et l'affichage de sa
     * description ; au clic, son retrait de la main (elle grossit puis « claque »
     * en s'effaçant) et la notification du clic.
     */
    private void addListeners(CardImage cardImage) {
        cardImage.addListener(new InputListener() {

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer != -1) return;
                hoverSound.play(1f, MathUtils.random(0.95f, 1.06f), 0f); // à peine varié d'une carte à l'autre
                cardImage.setHovered(true);
                cardImage.tiltToward(x);
                showTooltip(cardImage);
                notifyHover(cardImage);
            }

            @Override
            public boolean mouseMoved(InputEvent event, float x, float y) {
                cardImage.tiltToward(x);
                return false;
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (pointer != -1) return;
                cardImage.setHovered(false);
                tooltip.hide();
                if (hoverListener != null) hoverListener.accept(null);
            }

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (button == Input.Buttons.RIGHT) { // clic droit : fiche de la carte, sans la jouer
                    tooltip.hide();
                    if (onInspect != null && !hiddenImages.contains(cardImage)) onInspect.accept(cardOf.get(cardImage));
                    return true;
                }
                play(cardImage, cardImage.localToStageCoordinates(new Vector2(x, y)));
                return true;
            }
        });
    }

    /**
     * Joue la carte de {@code cardImage} (clic, ou touche 1 à 9) : une carte qui ne
     * peut pas être jouée tremble et reste dans la main, avec la raison dans son infobulle.
     *
     * @param clickPos point cliqué (coordonnées du Stage)
     */
    private void play(CardImage cardImage, Vector2 clickPos) {
        Vector2 cardCenter = cardImage.localToStageCoordinates(new Vector2(cardWidth / 2f, cardHeight / 2f));
        String reason = blockedReason.apply(cardOf.get(cardImage));
        if (reason != null) { // la carte ne peut pas être jouée : elle tremble et reste dans la main
            refuse(cardImage);
            showTooltip(cardImage); // avec la raison du refus
            if (refusedListener != null) refusedListener.onCardRefused(cardOf.get(cardImage), reason, cardCenter);
            return;
        }
        if (hoverListener != null) hoverListener.accept(null);
        Card card = cardOf.remove(cardImage);
        images.remove(cardImage);
        slotOf.remove(cardImage);
        hiddenImages.remove(cardImage);
        detach(cardImage);
        tooltip.hide();
        clickListener.onCardClicked(card, cardImage, cardCenter, clickPos);
    }

    /**
     * Touches 1 à 8 : joue la carte posée sur l'emplacement {@code slot} de la table
     * (0 : le plus à gauche), comme un clic.
     *
     * @return {@code false} si la main est bloquée ou si cet emplacement est vide
     */
    public boolean playAt(int slot) {
        if (locked || group.getTouchable() == Touchable.disabled) return false;
        CardImage cardImage = imageAt(slot);
        if (cardImage == null) return false;
        play(cardImage, cardImage.localToStageCoordinates(new Vector2(cardWidth / 2f, cardHeight / 2f)));
        return true;
    }

    /**
     * Maj + touche 1 à 8 : ouvre la fiche de la carte de cet emplacement (comme un clic droit).
     *
     * @return {@code false} s'il n'y a pas de carte visible à cet emplacement
     */
    public boolean inspectAt(int slot) {
        CardImage cardImage = imageAt(slot);
        if (cardImage == null || hiddenImages.contains(cardImage) || onInspect == null) return false;
        tooltip.hide();
        onInspect.accept(cardOf.get(cardImage));
        return true;
    }

    /** Ordre de tri de la main (2026-12-02) : par enseigne puis valeur, ou par valeur puis enseigne. */
    public enum HandSort { SUIT, RANK }

    /**
     * Range la main : les cartes gardent les emplacements occupés, mais y sont reposées dans
     * l'ordre {@code by}, de gauche à droite (l'As après le Roi). Les cartes sans enseigne ou sans rang vont à droite.
     *
     * @return {@code false} si la main est bloquée ou déjà dans cet ordre
     */
    public boolean sort(HandSort by) {
        if (locked || group.getTouchable() == Touchable.disabled || images.size() < 2) return false;
        List<Image> inHand = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (Image image : images) {
            if (!(image instanceof CardImage) || !image.isVisible() || !slotOf.containsKey(image)) return false;
            inHand.add(image);
            slots.add(slotOf.get(image));
        }
        slots.sort(null);
        List<Image> sorted = new ArrayList<>(inHand);
        sorted.sort((a, b) -> handOrder(by).compare(cardOf.get(a), cardOf.get(b)));
        boolean changed = false;
        for (int i = 0; i < sorted.size(); i++) {
            Integer before = slotOf.put(sorted.get(i), slots.get(i));
            changed |= !slots.get(i).equals(before);
        }
        if (!changed) return false;
        images.sort(java.util.Comparator.comparingInt(image -> slotOf.getOrDefault(image, Player.MAX_HAND_SIZE)));
        tooltip.hide();
        layout(true);
        return true;
    }

    /** @return l'ordre des cartes pour {@link #sort(HandSort)}. */
    static java.util.Comparator<Card> handOrder(HandSort by) {
        java.util.Comparator<Card> suit = java.util.Comparator.comparing(Card::getSuit,
            java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()));
        // l'As (rang 1) se range après le Roi ; une carte sans rang va tout à droite
        java.util.Comparator<Card> rank = java.util.Comparator.comparingInt(
            card -> card.getRank() == 1 ? 14 : card.getRank() > 0 ? card.getRank() : Integer.MAX_VALUE);
        java.util.Comparator<Card> first = by == HandSort.SUIT ? suit.thenComparing(rank) : rank.thenComparing(suit);
        return first.thenComparing(Card::getName);
    }

    /** @return l'image de la carte posée sur l'emplacement {@code slot}, ou {@code null} */
    private CardImage imageAt(int slot) {
        for (Image image : images) {
            if (slotOf(image) == slot && image instanceof CardImage cardImage && image.isVisible()) return cardImage;
        }
        return null;
    }

    /**
     * Bloque ou débloque la main : bloquée, ses cartes s'assombrissent et ne
     * réagissent plus (une carte comme le Bingo interdit d'en jouer d'autres).
     */
    public void setLocked(boolean locked) {
        this.locked = locked;
        group.setTouchable(locked ? Touchable.disabled : Touchable.childrenOnly);
        refreshBlocked();
        if (locked) {
            tooltip.hide();
            for (Image image : images) {
                if (image instanceof CardImage card) card.setHovered(false);
            }
        }
    }

    /** @param listener prévenu au survol d'une carte jouable et visible de la main, puis avec {@code null} à sa sortie */
    public void setHoverListener(java.util.function.Consumer<Card> listener) { this.hoverListener = listener; }

    private void notifyHover(CardImage cardImage) {
        if (hoverListener == null || hiddenImages.contains(cardImage)) return;
        Card card = cardOf.get(cardImage);
        if (card == null || (blockedReason != null && blockedReason.apply(card) != null)) return;
        hoverListener.accept(card);
    }

    /**
     * @param reason    pourquoi une carte ne peut pas être jouée en ce moment ({@code null} : elle le peut)
     * @param onRefused prévenu quand le joueur clique quand même sur une telle carte
     */
    public void setBlockedReason(Function<Card, String> reason, CardRefusedListener onRefused) {
        this.blockedReason   = reason;
        this.refusedListener = onRefused;
    }

    /**
     * Assombrit les cartes qui ne peuvent pas être jouées (toutes quand la main
     * est bloquée). À rappeler quand la raison peut avoir changé (ex : un
     * Recyclage vient de retirer un symbole).
     */
    public void refreshBlocked() {
        for (Image image : images) {
            boolean dark = locked || blockedReason.apply(cardOf.get(image)) != null;
            float tint = dark ? LOCKED_TINT : 1f;
            image.setColor(tint, tint, tint, image.getColor().a);
        }
    }

    /** Refus d'une carte : elle tremble de gauche à droite, sans quitter sa place. */
    private void refuse(CardImage cardImage) {
        cardImage.addAction(Actions.sequence(
            Actions.moveBy(REFUSE_SHAKE, 0f, 0.04f), Actions.moveBy(-REFUSE_SHAKE * 2f, 0f, 0.07f),
            Actions.moveBy(REFUSE_SHAKE * 2f, 0f, 0.07f), Actions.moveBy(-REFUSE_SHAKE, 0f, 0.04f)));
    }

    /** Sort la carte de la main : elle n'est plus cliquable et reste à la même place à l'écran, au-dessus du jeu. */
    private void detach(CardImage cardImage) {
        Vector2 pos = cardImage.localToStageCoordinates(new Vector2(0f, 0f));
        cardImage.clearListeners();
        cardImage.clearActions();
        cardImage.setTouchable(Touchable.disabled);
        cardImage.setRotation(0f);
        group.getParent().addActor(cardImage); // le calque de la table (ou le Stage)
        cardImage.setPosition(pos.x, pos.y);
    }

    /** Carte jouée : sortie de la main, elle grossit brièvement puis se tasse en s'effaçant. */
    public void slam(CardImage cardImage) {
        cardImage.addAction(Actions.sequence(
            Actions.scaleTo(SLAM_SCALE, SLAM_SCALE, SLAM_GROW, Interpolation.pow2Out),
            Actions.parallel(
                Actions.scaleTo(SLAM_END_SCALE, SLAM_END_SCALE, SLAM_FADE, Interpolation.pow2In),
                Actions.fadeOut(SLAM_FADE)),
            Actions.removeActor()));
    }
}
