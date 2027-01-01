package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.SymbolRegistry;
import fr.astratime.lucky.i18n.Lang;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tris de la Table du croupier : l'ordre des cartes de la collection (onglet
 * « Deck ») et des rouleaux possédés (onglet « Rouleaux »). Par défaut, ce que
 * le joueur emmène au combat (son deck, sa machine) s'affiche en premier.
 */
public final class TableSort {

    private TableSort() {}

    /** Tris des cartes de la collection. */
    public enum CardSort {
        /** Les cartes du deck d'abord, puis les autres ; chaque groupe par famille. */
        DECK_FIRST("Deck d'abord"),
        /** Par famille : Pique, Coeur, Trèfle, Carreau, puis archétypes, puis les autres ; de l'As au 2. */
        FAMILY("Famille"),
        /** Par valeur, de l'As au 2, toutes familles mêlées ; les cartes sans valeur à la fin. */
        VALUE("Valeur"),
        /** Par nom, de A à Z. */
        NAME("Nom"),
        /** Dans l'ordre où le joueur les a obtenues. */
        OBTAINED("Obtention");

        private final String label;

        CardSort(String label) { this.label = label; }

        /** @return le nom du tri, dans la langue choisie. */
        public String getLabel() { return Lang.t(label); }

        /** @return le tri suivant (le dernier revient au premier). */
        public CardSort next() { return values()[(ordinal() + 1) % values().length]; }
    }

    /** Filtres de la collection (2026-12-02) : n'afficher qu'une enseigne, les archétypes, les autres ou les nouvelles. */
    public enum CardFilter {
        ALL("Tout"),
        PIQUE("Pique"),
        COEUR("Coeur"),
        TREFLE("Trèfle"),
        CARREAU("Carreau"),
        /** Cartes d'archétype (sans enseigne). */
        ARCHETYPES("Archétypes"),
        /** Cartes sans enseigne ni archétype. */
        OTHERS("Autres"),
        /** Cartes obtenues depuis la dernière visite de la Table. */
        NEW("Nouvelles");

        private final String label;

        CardFilter(String label) { this.label = label; }

        /** @return le nom du filtre, dans la langue choisie. */
        public String getLabel() { return Lang.t(label); }

        /** @return le filtre suivant (le dernier revient au premier). */
        public CardFilter next() { return values()[(ordinal() + 1) % values().length]; }

        /** @return {@code true} si la carte {@code card} ({@code isNew} : pas encore vue) passe le filtre. */
        public boolean matches(Card card, boolean isNew) {
            return switch (this) {
                case ALL        -> true;
                case PIQUE      -> card.getSuit() == Card.Suit.PIQUE;
                case COEUR      -> card.getSuit() == Card.Suit.COEUR;
                case TREFLE     -> card.getSuit() == Card.Suit.TREFLE;
                case CARREAU    -> card.getSuit() == Card.Suit.CARREAU;
                case ARCHETYPES -> card.getSuit() == null && card.getArchetype() != null;
                case OTHERS     -> card.getSuit() == null && card.getArchetype() == null;
                case NEW        -> isNew;
            };
        }
    }

    /** Tris des rouleaux possédés. */
    public enum ReelSort {
        /** Les rouleaux de la machine d'abord (dans son ordre), puis les autres. */
        MACHINE_FIRST("Machine d'abord"),
        /** Du plus rare au plus commun ; à rareté égale, le plus cher à la boutique d'abord. */
        RARITY("Rareté"),
        /** Par nom, de A à Z. */
        NAME("Nom"),
        /** Les classiques, puis les autres dans l'ordre où le joueur les a obtenus. */
        OBTAINED("Obtention");

        private final String label;

        ReelSort(String label) { this.label = label; }

        /** @return le nom du tri, dans la langue choisie. */
        public String getLabel() { return Lang.t(label); }

        /** @return le tri suivant (le dernier revient au premier). */
        public ReelSort next() { return values()[(ordinal() + 1) % values().length]; }
    }

    /** Tris des onglets Cartes et Rouleau de la Boutique (retour d'un testeur, 2027-01-01). */
    public enum ShopSort {
        /** L'ordre de la Boutique (du moins cher au plus cher, par groupe). */
        SHOP("Boutique"),
        /** Du moins cher au plus cher. */
        PRICE_UP("Prix croissant"),
        /** Du plus cher au moins cher. */
        PRICE_DOWN("Prix décroissant"),
        /** Par nom, de A à Z. */
        NAME("Nom"),
        /** Par effet : cartes par famille (Pique, Coeur, Trèfle, Carreau, archétypes...), rouleaux attaque, bouclier, gains. */
        EFFECT("Effet");

        private final String label;

        ShopSort(String label) { this.label = label; }

        /** @return le nom du tri, dans la langue choisie. */
        public String getLabel() { return Lang.t(label); }

        /** @return le tri suivant (le dernier revient au premier). */
        public ShopSort next() { return values()[(ordinal() + 1) % values().length]; }
    }

    /**
     * @param cards  les cartes de la Boutique, dans son ordre
     * @param prices leur prix, par id
     * @return les cartes dans l'ordre du tri {@code sort} (à égalité, l'ordre de la Boutique)
     */
    public static List<Card> sortShopCards(List<Card> cards, Map<String, Long> prices, ShopSort sort) {
        List<Card> sorted = new ArrayList<>(cards);
        Comparator<Card> byPrice = Comparator.comparingLong(card -> prices.getOrDefault(card.getId(), 0L));
        switch (sort) {
            case SHOP       -> { }
            case PRICE_UP   -> sorted.sort(byPrice);
            case PRICE_DOWN -> sorted.sort(byPrice.reversed());
            case NAME       -> sorted.sort(Comparator.comparing(Card::getName, collator()));
            case EFFECT     -> sorted.sort(Comparator.comparingInt(TableSort::familyOrder).thenComparing(byPrice));
        }
        return sorted;
    }

    /**
     * @param reels  les rouleaux de la Boutique, dans son ordre
     * @param prices leur prix
     * @return les rouleaux dans l'ordre du tri {@code sort} (à égalité, l'ordre de la Boutique)
     */
    public static List<Symbol> sortShopReels(List<Symbol> reels, Map<Symbol, Long> prices, ShopSort sort) {
        List<Symbol> sorted = new ArrayList<>(reels);
        Comparator<Symbol> byPrice = Comparator.comparingLong(symbol -> prices.getOrDefault(symbol, 0L));
        switch (sort) {
            case SHOP       -> { }
            case PRICE_UP   -> sorted.sort(byPrice);
            case PRICE_DOWN -> sorted.sort(byPrice.reversed());
            case NAME       -> sorted.sort(Comparator.comparing(Symbol::getDisplayName, collator()));
            case EFFECT     -> sorted.sort(Comparator.comparingInt(TableSort::effectOrder).thenComparing(byPrice));
        }
        return sorted;
    }

    /** Attaque, puis bouclier, puis gains, puis les rouleaux à part (Joker, jauges...). */
    private static int effectOrder(Symbol symbol) {
        if (SymbolRegistry.getAttackSymbols().contains(symbol)) return 0;
        if (SymbolRegistry.getDefenseSymbols().contains(symbol)) return 1;
        if (SymbolRegistry.isGainSymbol(symbol)) return 2;
        return 3;
    }

    /**
     * @param cards la collection, dans l'ordre d'obtention
     * @param deck  exemplaires de chaque carte dans le deck, par id
     * @return les cartes dans l'ordre du tri {@code sort}
     */
    public static List<Card> sortCards(List<Card> cards, Map<String, Integer> deck, CardSort sort) {
        List<Card> sorted = new ArrayList<>(cards);
        Comparator<Card> byName = Comparator.comparing(Card::getName, collator());
        Comparator<Card> byFamily = Comparator.comparingInt(TableSort::familyOrder)
            .thenComparingInt(TableSort::valueOrder)
            .thenComparing(Card::isUpgraded)
            .thenComparing(byName);
        switch (sort) {
            case DECK_FIRST -> sorted.sort(Comparator.comparing((Card card) -> deck.getOrDefault(card.getId(), 0) <= 0)
                .thenComparing(byFamily));
            case FAMILY -> sorted.sort(byFamily);
            case VALUE  -> sorted.sort(Comparator.comparingInt(TableSort::valueOrder)
                .thenComparingInt(TableSort::familyOrder)
                .thenComparing(Card::isUpgraded)
                .thenComparing(byName));
            case NAME -> sorted.sort(byName.thenComparing(Card::isUpgraded));
            case OBTAINED -> { }
        }
        return sorted;
    }

    /**
     * @param owned   les rouleaux possédés, dans l'ordre d'obtention
     * @param machine les rouleaux de la machine, dans son ordre
     * @return les rouleaux dans l'ordre du tri {@code sort}
     */
    public static List<Symbol> sortReels(List<Symbol> owned, List<Symbol> machine, ReelSort sort) {
        List<Symbol> sorted = new ArrayList<>(owned);
        switch (sort) {
            case MACHINE_FIRST -> sorted.sort(Comparator.comparingInt((Symbol symbol) -> {
                int index = machine.indexOf(symbol);
                return index < 0 ? Integer.MAX_VALUE : index;
            }));
            case RARITY -> sorted.sort(Comparator.comparingInt((Symbol symbol) -> -symbol.getRarity().jackpotSpins)
                .thenComparingLong(symbol -> -ReelShop.getPrices().getOrDefault(symbol, 0L)));
            case NAME -> sorted.sort(Comparator.comparing(Symbol::getDisplayName, collator()));
            case OBTAINED -> { }
        }
        return sorted; // les tris de Java gardent l'ordre d'obtention à égalité
    }

    /** Pique, Coeur, Trèfle, Carreau, puis les archétypes (dans leur ordre), puis les autres cartes. */
    private static int familyOrder(Card card) {
        if (card.getSuit() != null) return switch (card.getSuit()) {
            case PIQUE   -> 0;
            case COEUR   -> 1;
            case TREFLE  -> 2;
            case CARREAU -> 3;
        };
        if (card.getArchetype() != null) return 4 + card.getArchetype().ordinal();
        return 100;
    }

    /** As d'abord, puis Roi, Dame, Valet, 10 … 2 ; les cartes sans valeur à la fin. */
    private static int valueOrder(Card card) {
        if (!card.hasRank()) return 100;
        return card.getRank() == 1 ? 0 : 14 - card.getRank();
    }

    private static Collator collator() {
        Collator collator = Collator.getInstance(Lang.isEnglish() ? Locale.ENGLISH : Locale.FRENCH);
        collator.setStrength(Collator.PRIMARY);
        return collator;
    }
}
