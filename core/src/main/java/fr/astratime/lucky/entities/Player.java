package fr.astratime.lucky.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Iterator;
import java.util.Random;

/**
 * Le joueur : points de vie, deck/défausse/main courante, machine à sous
 * personnelle, gains accumulés et modificateurs de combat du tour
 * (bouclier).
 */
public class Player {

    /** Nombre maximum de cartes (non jouées) sur la table pendant un tour. */
    public static final int MAX_HAND_SIZE = 8;
    /** PV max du joueur sans rang. */
    public static final int BASE_HP = 100;

    private final String      name;
    private final DiscardPile discardPile = new DiscardPile();
    private final Deck        deck;
    private final SlotMachine slotMachine;
    /** Machine choisie à la Table du croupier : celle de chaque nouveau combat (l'échoppe ne la change que le temps d'un combat). */
    private final List<Symbol> tableReels;
    /** Bonus de son rang (PV max compris), acheté à la boutique. */
    private final RankBonus   rankBonus;
    /** Effets de cartes qui durent plusieurs tours (Recyclage, Porte-bonheur). */
    private final LastingEffects lastingEffects = new LastingEffects();
    /** Cartes sur la table, pas encore jouées ce tour. */
    private final List<Card>  currentHand = new ArrayList<>();
    /** Cartes jouées ce tour : quittent la main, rejoignent la défausse en fin de tour. */
    private final List<Card>  playedCards = new ArrayList<>();
    private       int         hp;
    private final int         maxHp;
    /** PV max d'origine, avant le rang et le Prestige (pour le combat suivant). */
    private final int         baseMaxHp;

    /** Monnaie gagnée en combat. Servira à acheter des bonus en combat. */
    private double gains = 0; // en double : les gains dépassent vite le milliard (voir BigNumber)
    /** Gains rapportés par la cagnotte du Jeu bonus pendant cette descente : ils ne se misent pas. */
    private double potWinnings = 0;

    /** Bouclier accumulé ce tour par les DefenseAction. */
    private int shield = 0;
    /** Assurance : PV que l'ennemi peut retirer en tout ce tour (-1 : pas de plafond). */
    private int damageCap = -1;
    /** PV retirés par l'ennemi depuis le début du tour (pour l'Assurance). */
    private int damageTakenThisTurn = 0;
    /** Casques : chacun bloque entièrement le prochain coup reçu. */
    private int helmets = 0;
    /** Corde de rappel : prête à retenir le joueur à 1 PV ; elle ne sert qu'une fois par combat. */
    private boolean ropeReady = false;
    private boolean ropeUsed  = false;
    /** La Corde de rappel vient de retenir le joueur (texte à montrer). */
    private boolean ropeSaved = false;
    /** Cartes confisquées (Fouille) : absentes du combat, elles reviennent au suivant. */
    private final List<Card> confiscated = new ArrayList<>();
    /** Cartes volées (Abordage), avec les tours du joueur qu'il leur reste à passer chez l'ennemi. */
    private final List<StolenCard> stolen = new ArrayList<>();

    /** Une carte volée par l'Abordage et les tours qu'elle doit encore manquer. */
    private static final class StolenCard {
        final Card card;
        int turnsLeft;

        StolenCard(Card card, int turnsLeft) {
            this.card      = card;
            this.turnsLeft = turnsLeft;
        }
    }

    /** Soif : diviseur des soins, et si le joueur s'est soigné ce tour. */
    /** Lumière du bingo : ce tour, le bouclier absorbe en soignant, et ce qu'il absorbe sera rendu à l'ennemi. */
    private boolean lightAbsorbing;
    /** Lumière du bingo : les dégâts absorbés, rendus en un coup au tour suivant. */
    private long lightAbsorbed;
    private int healDivisor = 1;
    private boolean healedThisTurn;

    /**
     * @param name     nom affiché du joueur
     * @param maxHp    points de vie maximum (le joueur démarre à pleine vie)
     * @param cards    cartes composant le deck initial (mélangées à la construction du Deck)
     */
    public Player(String name, int maxHp, List<Card> cards) {
        this(name, maxHp, cards, RankBonus.NONE, Symbol.classicReels());
    }

    /**
     * @param maxHp     points de vie maximum, avant le bonus du rang et du Prestige
     * @param rankBonus bonus du rang du joueur (PV max, valeur de base des rouleaux)
     * @param reels     symboles de sa machine à sous (le Joker s'y ajoute toujours)
     */
    /**
     * @return le coup de référence d'un joueur de bonus {@code rankBonus}, sans Jeton de rang : un symbole d'attaque
     *         moyen plus l'attaque du rang et du Prestige (voir {@code CombatContext.referenceHit()})
     */
    public static long referenceHit(RankBonus rankBonus) {
        int base = fr.astratime.lucky.entities.context.CombatContext.REFERENCE_SYMBOL + rankBonus.attack();
        return base + rankBonus.guardBonus(base);
    }

    public Player(String name, int maxHp, List<Card> cards, RankBonus rankBonus, List<Symbol> reels) {
        this.name        = name;
        this.rankBonus   = rankBonus;
        this.baseMaxHp   = maxHp;
        this.maxHp       = maxHp + rankBonus.hp() + rankBonus.guardBonus(maxHp + rankBonus.hp()); // le Prestige compte le rang
        this.hp          = this.maxHp;
        this.lastingEffects.setMaxBloodFromHp(this.maxHp);
        this.lastingEffects.setMaxVaultFromReferenceHit(referenceHit(rankBonus));
        this.deck        = new Deck(cards, discardPile);
        this.slotMachine = new SlotMachine(reels);
        this.tableReels  = List.copyOf(reels);
    }

    /**
     * Inflige des dégâts au joueur : le bouclier accumulé absorbe les dégâts
     * en priorité, seul l'excédent (s'il y en a) retire des points de vie,
     * sans jamais descendre sous 0.
     *
     * @param damage dégâts bruts, avant absorption par le bouclier
     * @return les dégâts effectivement retirés des points de vie (après bouclier)
     */
    public int takeDamage(int damage) {
        return takeDamage(damage, false);
    }

    /**
     * Comme {@link #takeDamage(int)} ; avec {@code pierceShield} (Forage), le
     * coup traverse le bouclier sans l'user. Un Casque bloque le coup entier.
     */
    public int takeDamage(int damage, boolean pierceShield) {
        return takeDamage(damage, pierceShield ? 0 : 100);
    }

    /**
     * Comme {@link #takeDamage(int)}, quand seuls {@code shieldPercent} % du
     * bouclier peuvent absorber le coup (le Videur : 50 % ; le Forage : 0 %).
     */
    public int takeDamage(int damage, int shieldPercent) {
        boolean invincible = damage > 0 && lastingEffects.getReelGauges().isInvincible(); // Roi démon, Apôtre de la Chance
        if (invincible && !lightAbsorbing) return 0;
        if (damage > 0 && helmets > 0 && !invincible) { // Casque : le coup rebondit
            helmets--;
            return 0;
        }
        int absorbed  = Math.min((int) ((long) shield * Math.max(0, Math.min(100, shieldPercent)) / 100), damage);
        shield -= absorbed;
        if (lightAbsorbing && absorbed > 0) { // Lumière du bingo : le coup absorbé soigne, et sera rendu
            lightAbsorbed += absorbed;
            heal(absorbed);
        }
        if (invincible) return 0; // invincible : seule la Lumière du bingo prend le coup dans le bouclier
        int remaining = damage - absorbed;
        int actualLoss = Math.min(hp, remaining);
        if (damageCap >= 0) actualLoss = Math.min(actualLoss, Math.max(0, damageCap - damageTakenThisTurn)); // Assurance
        if (ropeReady && actualLoss >= hp && hp > 0) { // Corde de rappel : il reste à 1 PV
            actualLoss = hp - 1;
            ropeReady  = false;
            ropeUsed   = true;
            ropeSaved  = true;
        }
        hp -= actualLoss;
        damageTakenThisTurn += actualLoss;
        return actualLoss;
    }
    /**
     * Rend {@code amount} points de vie, sans dépasser le maximum.
     *
     * @return les points de vie réellement rendus (0 si le joueur était déjà au maximum)
     */
    public int heal(int amount) {
        if (amount > 0) healedThisTurn = true;
        amount = afterThirst(amount); // Soif (Désert de Braise)
        // en long : un soin énorme ne doit pas déborder et faire perdre des PV
        int healed = (int) (Math.min((long) maxHp, (long) hp + Math.max(0, amount)) - hp);
        hp += healed;
        return healed;
    }

    /** @return {@code amount} après la Soif (soins divisés), ce que le joueur reçoit vraiment. */
    public int afterThirst(int amount) { return healDivisor > 1 ? amount / healDivisor : amount; }

    /**
     * Soigne de {@code amount} et met le vrai surplus (au-delà des PV max) dans le Sang. Sous la Soif, la part
     * retirée par la division est perdue : elle ne remplit pas le Sang.
     *
     * @return les PV rendus et le Sang ajouté
     */
    public HealResult healOverflowToBlood(int amount) {
        int received = afterThirst(amount);
        int healed = heal(amount);
        int before = lastingEffects.getBlood();
        lastingEffects.addBlood(Math.max(0, received - healed));
        return new HealResult(healed, lastingEffects.getBlood() - before);
    }

    /** Ce qu'un soin a rendu : PV et Sang (le Sang ajouté tient compte de son plafond). */
    public record HealResult(int healed, int blood) { }

    /** Soif : les soins sont divisés par {@code divisor} (1 : soins entiers). */
    public void setHealDivisor(int divisor) { healDivisor = Math.max(1, divisor); }

    /** @return {@code true} si le joueur s'est soigné depuis le dernier appel (la Soif le surveille), et l'oublie. */
    public boolean takeHealed() {
        boolean healed = healedThisTurn;
        healedThisTurn = false;
        return healed;
    }

    /**
     * Brûlure : {@code percent} % du bouclier fondent.
     *
     * @return le bouclier perdu
     */
    public int meltShield(int percent) {
        int melted = (int) ((long) shield * Math.max(0, Math.min(100, percent)) / 100);
        shield -= melted;
        return melted;
    }
    /**
     * Retire {@code amount} points de vie sans passer par le bouclier, sans
     * jamais descendre sous 1 PV (Pacte de sang : on ne meurt pas de sa propre carte).
     *
     * @return les points de vie réellement retirés
     */
    public int sacrificeHp(int amount) {
        int lost = Math.max(0, Math.min(amount, hp - 1));
        hp -= lost;
        return lost;
    }

    /** @return {@code true} si le joueur n'a plus de points de vie. */
    public boolean isDefeated()        { return hp <= 0; }

    /** @return la proportion de vie restante, entre 0 et 1 (utilisé par les effets conditionnels). */
    public float getHpRatio() { return (float) hp / maxHp; }

    /**
     * Ajoute {@code amount} aux gains accumulés. Une perte ne fait jamais passer
     * les gains sous 0 (ni n'aggrave une dette de la Taxe) ; ce qui est perdu ou
     * dépensé l'est d'abord en Fausse monnaie.
     */
    /** La cagnotte du Jeu bonus a rapporté {@code amount} gains : ils ne pourront pas être misés (voir {@link #getStakeableGains}). */
    public void addPotWinnings(double amount) { potWinnings = BigNumber.add(potWinnings, Math.max(0, amount)); }

    /**
     * @return les gains que la Mise peut prendre : tous, sauf ceux rapportés par la
     *         cagnotte pendant cette descente (sinon la cagnotte se nourrirait d'elle-même
     *         et grossirait sans fin d'un Jeu bonus à l'autre)
     */
    public double getStakeableGains() { return Math.max(0, gains - potWinnings); }

    /**
     * Ajoute {@code amount} gains calculés sur les gains actuels (Marteau du cordonnier, Pari,
     * Tapis...) : la part qui vient des gains de la cagnotte reste non misable, sinon elle
     * repartirait dans la cagnotte et la ferait grossir sans fin (Chope, Cocktail des abysses).
     */
    public void addGainsOnCurrent(double amount) {
        double fromPot = potShare(amount, 0);
        addGains(amount);
        addPotWinnings(fromPot);
    }

    /**
     * @param amount  gains ajoutés en proportion des gains actuels (plus {@code pending})
     * @param pending gains déjà demandés mais pas encore crédités (cartes jouées), qui ne viennent pas de la cagnotte
     * @return la part de {@code amount} qui vient des gains de la cagnotte
     */
    public double potShare(double amount, double pending) {
        double base = gains + pending;
        if (amount <= 0 || base <= 0 || potWinnings <= 0) return 0;
        return amount * Math.min(1, potWinnings / base);
    }

    /** @return les gains rapportés par la cagnotte qui restent : ils ne se misent pas (mais se dépensent en premier). */
    public double getPotWinnings() { return potWinnings; }

    public void addGains(double amount) {
        double before = gains;
        gains = amount >= 0 ? BigNumber.add(gains, amount)
                            : Math.max(Math.min(0, gains), gains + amount);
        if (gains < before) lastingEffects.spendFakeGains(before - gains);
        capPotWinnings();
    }

    /**
     * Les gains rapportés par la cagnotte ne peuvent pas dépasser les gains restants :
     * une fois volés ou dépensés, ils ne bloquent plus la Mise (sinon, après une
     * Faillite, les nouveaux gains restaient « impossibles à miser » jusqu'à la fin de la descente).
     */
    private void capPotWinnings() {
        potWinnings = Math.min(potWinnings, Math.max(0, gains));
    }

    /**
     * Taxe (le Comptable) : retire {@code percent} % des gains, puis encore
     * {@code flat} ; les gains peuvent passer sous zéro.
     *
     * @return les gains retirés
     */
    public double payTax(int percent, int flat) {
        double taxed = BigNumber.percent(Math.max(0, gains), percent) + flat;
        lastingEffects.spendFakeGains(Math.max(0, Math.min(gains, taxed)));
        gains -= taxed;
        capPotWinnings();
        return taxed;
    }

    /**
     * Paie le coût d'un tirage (ou un achat) : les gains peuvent passer sous zéro (la dette,
     * voir {@link SpinEconomy.Debt}) ; la Fausse monnaie part la première. Ce qui est dépensé
     * part d'abord des gains rapportés par la cagnotte : dépenser ne retire donc rien aux
     * gains qu'on peut miser tant qu'il reste des gains de la cagnotte (sinon, après un gros
     * Jeu bonus, quelques tirages suffisaient à bloquer la Mise malgré des gains énormes).
     */
    public void paySpin(double cost) {
        double spent = Math.max(0, Math.min(gains, cost));
        lastingEffects.spendFakeGains(spent);
        potWinnings = Math.max(0, potWinnings - spent);
        gains -= cost;
        capPotWinnings();
    }

    /**
     * Paie la Mise {@code amount}, prise sur les gains qu'on peut miser (voir
     * {@link #getStakeableGains}) : les gains rapportés par la cagnotte restent intacts.
     */
    public void payStake(double amount) {
        lastingEffects.spendFakeGains(Math.max(0, Math.min(gains, amount)));
        gains -= amount;
        capPotWinnings();
    }

    /**
     * Consomme un pourcentage des gains actuels (ex : coût d'un As de Trèfle).
     *
     * @param percent pourcentage à consommer (0.3f = 30%)
     * @return le montant effectivement consommé
     */
    public double consumeGainsPercent(float percent) {
        return consumeGains(BigNumber.round(Math.max(0, gains) * percent));
    }

    /**
     * Consomme {@code amount} gains (ex : l'As de Pique ne prend que ce qui lui sert).
     *
     * @return le montant consommé
     */
    public double consumeGains(double amount) {
        amount = Math.max(0, amount);
        lastingEffects.spendFakeGains(amount);
        gains -= amount;
        capPotWinnings();
        return amount;
    }

    // -------------------------------------------------------------------------
    // Main, cartes jouées et défausse
    // -------------------------------------------------------------------------

    /**
     * Pioche {@code count} cartes du deck. Celles qui tiennent dans la main
     * (jusqu'à {@link #MAX_HAND_SIZE}) la rejoignent, le surplus part
     * directement à la défausse.
     *
     * @param count nombre de cartes à piocher
     * @return les cartes ajoutées à la main et celles défaussées faute de place
     */
    public DrawResult draw(int count) {
        List<Card> drawn = deck.draw(count);
        int room = Math.max(0, MAX_HAND_SIZE - currentHand.size());
        List<Card> added     = drawn.subList(0, Math.min(room, drawn.size()));
        List<Card> discarded = drawn.subList(added.size(), drawn.size());
        currentHand.addAll(added);
        discardPile.addAll(discarded);
        return new DrawResult(added, discarded);
    }

    /**
     * Joue une carte de la main : elle quitte la table et reste de côté
     * jusqu'à la fin du tour (elle ne peut donc pas être repiochée ce tour-ci).
     *
     * @param card carte jouée
     * @return {@code false} si la carte n'était pas dans la main (rien n'est fait)
     */
    public boolean playCard(Card card) {
        if (!currentHand.remove(card)) return false;
        if (!card.isConsumable()) playedCards.add(card); // une carte consommable disparaît
        return true;
    }

    /**
     * Remplace une carte de la main par une autre, à la même place (ex : sa
     * couleur changée par l'Arc-en-ciel).
     *
     * @return {@code false} si {@code card} n'était pas dans la main (rien n'est fait)
     */
    public boolean replaceInHand(Card card, Card replacement) {
        int index = currentHand.indexOf(card);
        if (index < 0) return false;
        currentHand.set(index, replacement);
        return true;
    }

    /**
     * Remplace, dans la main et parmi les cartes jouées, chaque carte présente
     * dans {@code originals} par sa carte d'origine (fin de l'effet d'un Arc-en-ciel).
     */
    public void restoreCards(Map<Card, Card> originals) {
        currentHand.replaceAll(card -> originals.getOrDefault(card, card));
        playedCards.replaceAll(card -> originals.getOrDefault(card, card));
    }

    /**
     * Pose une nouvelle carte sur la table s'il reste un emplacement libre,
     * sinon la glisse dans le deck, à une place au hasard.
     *
     * @return {@code true} si la carte a rejoint la main
     */
    public boolean addToHandOrDeck(Card card) {
        if (currentHand.size() < MAX_HAND_SIZE) {
            currentHand.add(card);
            return true;
        }
        deck.insertRandomly(card);
        return false;
    }

    /**
     * Pose une nouvelle carte sur la table s'il reste un emplacement libre,
     * sinon la met directement dans la défausse.
     *
     * @return {@code true} si la carte a rejoint la main
     */
    public boolean addToHandOrDiscard(Card card) {
        if (currentHand.size() < MAX_HAND_SIZE) {
            currentHand.add(card);
            return true;
        }
        discardPile.addAll(List.of(card));
        return false;
    }

    /**
     * Fin de tour : envoie à la défausse les cartes jouées puis celles restées
     * sur la table, et vide la main.
     *
     * @return les cartes restées sur la table (non jouées), dans leur ordre dans la main
     */
    public List<Card> discardHand() {
        List<Card> remaining = new ArrayList<>(currentHand);
        discardPile.addAll(playedCards);
        discardPile.addAll(remaining);
        playedCards.clear();
        currentHand.clear();
        return remaining;
    }

    /**
     * Combat suivant d'une épreuve : un joueur sans effet en cours ni bouclier,
     * qui garde ses PV, ses gains et toutes ses cartes (achats compris),
     * réunies dans son deck.
     *
     * @return le joueur prêt pour le combat suivant
     */
    public Player nextCombat() {
        List<Card> cards = new ArrayList<>(deck.getCards());
        cards.addAll(discardPile.getCards());
        cards.addAll(currentHand);
        cards.addAll(playedCards);
        cards.addAll(confiscated); // confisquées le temps d'un combat seulement
        for (StolenCard theft : stolen) cards.add(theft.card); // volées : elles reviennent au plus tard au combat suivant
        Player next = new Player(name, baseMaxHp, cards, rankBonus, tableReels);
        next.hp = hp; // les PV perdus ne reviennent pas d'un combat à l'autre
        next.gains = gains;
        next.potWinnings = potWinnings;
        return next;
    }

    /**
     * Le joueur perd tous ses PV d'un coup, sans que rien ne le protège (Dernier
     * tirage perdu, Temps Mort écoulé).
     *
     * @return les PV perdus
     */
    public int loseAllHp() {
        int lost = hp;
        hp = 0;
        return lost;
    }

    /** Lumière du bingo : jusqu'à la fin du tour, le bouclier absorbe les coups en soignant d'autant. */
    public void absorbWithLight() { lightAbsorbing = true; }

    /** @return {@code true} si la Lumière du bingo absorbe les coups ce tour. */
    public boolean isLightAbsorbing() { return lightAbsorbing; }

    /** @return les dégâts absorbés par la Lumière du bingo, à rendre au prochain tour, et les oublie. */
    public long takeLightAbsorbed() {
        long absorbed = lightAbsorbed;
        lightAbsorbed = 0;
        return absorbed;
    }

    /** @return les dégâts absorbés par la Lumière du bingo, à rendre au prochain tour. */
    public long getLightAbsorbed() { return lightAbsorbed; }

    /** Ajoute {@code amount} au bouclier accumulé ce tour. */
    public void addShield(int amount) { shield += amount; }

    /** Réinitialise le bouclier en fin de tour. */
    public void resetTurnDefenses() {
        shield = 0;
        lightAbsorbing = false;
        damageCap = -1;
        damageTakenThisTurn = 0;
    }

    /**
     * Assurance : jusqu'à la fin du tour, les coups de l'ennemi ne retirent pas
     * plus de {@code percent} % des PV max en tout.
     */
    public void insure(int percent) {
        int cap = Math.round(maxHp * percent / 100f);
        damageCap = damageCap < 0 ? cap : Math.min(damageCap, cap);
    }

    /** Casque : le prochain coup reçu est bloqué entièrement. */
    public void addHelmet() { helmets++; }

    /**
     * Corde de rappel : le prochain coup qui devrait tuer le joueur le laisse
     * à 1 PV. Une fois par combat.
     *
     * @return {@code false} si elle a déjà servi dans ce combat
     */
    public boolean addRope() {
        if (ropeUsed) return false;
        ropeReady = true;
        return true;
    }

    /** @return {@code true} si la Corde de rappel est prête. */
    public boolean hasRope() { return ropeReady; }

    /** @return {@code true} si la Corde de rappel vient de retenir le joueur (une seule fois). */
    public boolean takeRopeSaved() {
        boolean saved = ropeSaved;
        ropeSaved = false;
        return saved;
    }

    /** @return les Casques prêts à bloquer un coup. */
    public int getHelmets() { return helmets; }

    /**
     * Abordage : {@code card} est volée, sur la table ou parmi les cartes
     * jouées ; elle manque les {@code turns} prochains tours du joueur, puis
     * revient dans son deck (voir {@link #returnStolenCards()}).
     *
     * @return {@code false} si le joueur ne l'avait ni en main ni parmi les cartes jouées
     */
    public boolean steal(Card card, int turns) {
        if (!currentHand.remove(card) && !playedCards.remove(card)) return false;
        stolen.add(new StolenCard(card, turns));
        return true;
    }

    /**
     * Début du tour du joueur, avant la pioche : chaque carte volée passe un
     * tour de plus chez l'ennemi ; celles qui ont manqué tous leurs tours
     * reviennent dans le deck, à une place au hasard.
     *
     * @return les cartes rendues ce tour
     */
    public List<Card> returnStolenCards() {
        List<Card> returned = new ArrayList<>();
        for (Iterator<StolenCard> it = stolen.iterator(); it.hasNext(); ) {
            StolenCard theft = it.next();
            if (theft.turnsLeft > 0) {
                theft.turnsLeft--;
                continue;
            }
            it.remove();
            deck.insertRandomly(theft.card);
            returned.add(theft.card);
        }
        return returned;
    }

    /**
     * Fouille (la Sécurité) : une carte tirée au hasard du deck (sinon de la
     * défausse) est confisquée jusqu'à la fin du combat.
     *
     * @return la carte confisquée, ou {@code null} s'il n'y en avait plus
     */
    public Card frisk(Random random) {
        List<Card> pile = !deck.getCards().isEmpty() ? deck.getCards() : discardPile.getCards();
        if (pile.isEmpty()) return null;
        Card card = pile.get(random.nextInt(pile.size()));
        if (pile == deck.getCards()) deck.getCards().remove(card);
        else discardPile.remove(card);
        confiscated.add(card);
        return card;
    }

    /** @return les cartes confisquées ce combat (Fouille). */
    public List<Card> getConfiscated() { return Collections.unmodifiableList(confiscated); }

    /** @return les cartes volées en ce moment (Abordage), qui reviendront dans le deck. */
    public List<Card> getStolen() { return stolen.stream().map(theft -> theft.card).toList(); }

    /** @return toutes les cartes du joueur ce combat : deck, défausse, main et cartes jouées. */
    public List<Card> getAllCards() {
        List<Card> cards = new ArrayList<>(deck.getCards());
        cards.addAll(discardPile.getCards());
        cards.addAll(currentHand);
        cards.addAll(playedCards);
        return cards;
    }

    /**
     * Retire {@code card} de la main sans la défausser (une carte qui disparaît
     * en fin de tour, comme le Scorbut).
     *
     * @return {@code false} si elle n'était pas dans la main
     */
    public boolean removeFromHand(Card card) { return currentHand.remove(card); }

    /** Malédiction : {@code card}, retirée de la main, retourne sous le deck. @return {@code false} si elle n'y était pas */
    public boolean buryInDeck(Card card) {
        if (!currentHand.remove(card)) return false;
        deck.putAtBottom(card);
        return true;
    }

    /** Envoie {@code card}, retirée de la main, dans la défausse (Grignotage, Scorbut qui la remplace). */
    public boolean discardFromHand(Card card) {
        if (!currentHand.remove(card)) return false;
        discardPile.addAll(List.of(card));
        return true;
    }

    /** @return les PV que l'ennemi peut encore retirer ce tour (Assurance), ou -1 sans plafond. */
    public int getDamageCapLeft() { return damageCap < 0 ? -1 : Math.max(0, damageCap - damageTakenThisTurn); }

    /** @return le nom affiché du joueur. */
    public String      getName()                   { return name; }
    /** @return les points de vie actuels. */
    public int         getHp()                     { return hp; }
    /** @return les points de vie maximum. */
    public int         getMaxHp()                  { return maxHp; }
    /** @return la défausse du joueur. */
    public DiscardPile getDiscardPile()             { return discardPile; }
    /** @return le deck du joueur. */
    public Deck        getDeck()                    { return deck; }
    /** @return les bonus de son rang. */
    public RankBonus   getRankBonus()               { return rankBonus; }
    /** @return la machine à sous personnelle du joueur. */
    public SlotMachine getSlotMachine()             { return slotMachine; }
    /** @return les effets de cartes qui durent plusieurs tours pendant ce combat. */
    public LastingEffects getLastingEffects()      { return lastingEffects; }
    /** @return les cartes sur la table, pas encore jouées ce tour (vue non modifiable). */
    public List<Card>  getCurrentHand()             { return Collections.unmodifiableList(currentHand); }
    /** @return les cartes jouées ce tour (vue non modifiable). */
    public List<Card>  getPlayedCards()             { return Collections.unmodifiableList(playedCards); }
    /** @return les gains accumulés. */
    public double      getGains()                   { return gains; }
    /** @return le bouclier accumulé ce tour. */
    public int         getShield()                  { return shield; }
}
