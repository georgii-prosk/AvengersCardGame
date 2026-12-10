package com.avengers.cardgame.command;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты кодека callback-данных.
 */
class CallbackCodecTest {

    private final CallbackCodec codec = new CallbackCodec();

    @Test
    @DisplayName("Кодирует и декодирует действие с аргументами")
    void roundTrip() {
        String encoded = codec.encode("abc123", "buy", "42", "100");

        CallbackData decoded = codec.decode(encoded).orElseThrow();

        assertEquals("abc123", decoded.token());
        assertEquals("buy", decoded.action());
        assertEquals(List.of("42", "100"), decoded.args());
    }

    @Test
    @DisplayName("Игнорирует строку без префикса")
    void rejectsForeignData() {
        assertTrue(codec.decode("/start").isEmpty());
        assertTrue(codec.decode("f:").isEmpty());
    }

    @Test
    @DisplayName("Экранирует разделитель и не-ASCII аргументы")
    void escapesSpecialCharacters() {
        String encoded = codec.encode("abc123", "buy", "42:100", "пробел");

        CallbackData decoded = codec.decode(encoded).orElseThrow();

        assertEquals("abc123", decoded.token());
        assertEquals("buy", decoded.action());
        assertEquals(List.of("42:100", "пробел"), decoded.args());
    }

    @Test
    @DisplayName("Запрещает callback-данные длиннее лимита Telegram")
    void rejectsTooLongData() {
        String longArgument = "x".repeat(64);

        assertThrows(IllegalArgumentException.class,
                () -> codec.encode("abc123", "buy", longArgument));
    }
}
