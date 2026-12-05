package fr.astratime.lucky.views;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Emplacements des cartes de la main : une carte garde le sien, les nouvelles prennent les places libres. */
class HandSlotsTest {

    @Test
    void emptyRowCentersTheHand() {
        assertEquals(List.of(2, 3, 4, 5), HandView.freeSlots(new boolean[8], 4));
        assertEquals(List.of(1, 2, 3, 4, 5), HandView.freeSlots(new boolean[8], 5)); // impaire : un demi-emplacement à gauche
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7), HandView.freeSlots(new boolean[8], 8));
    }

    @Test
    void newCardsTakeTheFreeSlotsNearestTheCenter() {
        boolean[] taken = {false, false, true, false, true, true, false, false};
        assertEquals(List.of(3), HandView.freeSlots(taken, 1));
        assertEquals(List.of(1, 3), HandView.freeSlots(taken, 2));
        assertEquals(List.of(1, 3, 6), HandView.freeSlots(taken, 3));
    }

    @Test
    void neverMoreThanTheFreeSlots() {
        boolean[] taken = {true, true, true, true, true, true, true, false};
        assertEquals(List.of(7), HandView.freeSlots(taken, 3));
    }
}
