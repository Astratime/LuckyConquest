package fr.astratime.lucky.input;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class InputHintsTest {

    @AfterEach
    void back() { InputHints.useMouseAndKeyboard(); }

    @Test
    void followsTheLastDeviceUsed() {
        assertFalse(InputHints.isPad());
        InputHints.usePad();
        assertTrue(InputHints.isPad());
        InputHints.useMouseAndKeyboard();
        assertFalse(InputHints.isPad());
    }
}
