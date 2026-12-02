package com.avengers.cardgame.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Тесты для {@link MarketCommission}.
 */
class MarketCommissionTest {

    @Test
    @DisplayName("Принимает комиссию в диапазоне 0..100")
    void acceptsValidCommission() {
        Assertions.assertEquals(0, new MarketCommission(0).percent());
        Assertions.assertEquals(100, new MarketCommission(100).percent());
        Assertions.assertEquals(5, new MarketCommission(5).percent());
    }

    @Test
    @DisplayName("Бросает исключение при комиссии вне диапазона 0..100")
    void throwsOnCommissionOutOfRange() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new MarketCommission(-1));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new MarketCommission(101));
    }
}
