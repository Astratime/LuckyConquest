package fr.astratime.lucky.views;

import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.loaders.CardLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tri de la main : par enseigne puis valeur, ou par valeur puis enseigne ; l'As après le Roi. */
class HandSortTest {

    private static final Function<String, Card> CARDS = CardLoader.cardFactory(path -> {
        try {
            return Files.readString(Path.of("..", "assets").resolve(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    });

    private static List<String> sorted(HandView.HandSort by, String... ids) {
        List<Card> cards = new ArrayList<>();
        for (String id : ids) cards.add(CARDS.apply(id));
        cards.sort(HandView.handOrder(by));
        return cards.stream().map(Card::getId).toList();
    }

    @Test
    void bySuitThenRank() {
        assertEquals(List.of("11_coeur", "1_coeur", "12_trefle", "13_pique"),
            sorted(HandView.HandSort.SUIT, "13_pique", "1_coeur", "12_trefle", "11_coeur"));
    }

    @Test
    void byRankThenSuit() {
        assertEquals(List.of("11_coeur", "12_trefle", "13_pique", "1_coeur"),
            sorted(HandView.HandSort.RANK, "13_pique", "1_coeur", "12_trefle", "11_coeur"));
    }
}
