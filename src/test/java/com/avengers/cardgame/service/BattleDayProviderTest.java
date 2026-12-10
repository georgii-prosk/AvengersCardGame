package com.avengers.cardgame.service;

import com.avengers.cardgame.service.impl.BattleDayProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Тесты для {@link BattleDayProvider}.
 */
class BattleDayProviderTest {

    @Test
    @DisplayName("До часа начала суток возвращает предыдущую дату")
    void returnsPreviousDateBeforeStartHour() {
        BattleDayProvider provider = new BattleDayProvider(6,
                Clock.fixed(Instant.parse("2026-01-01T05:59:59Z"), ZoneOffset.UTC));

        Assertions.assertEquals(LocalDate.of(2025, 12, 31), provider.currentDay());
    }

    @Test
    @DisplayName("В час начала суток возвращает текущую дату")
    void returnsCurrentDateAtStartHour() {
        BattleDayProvider provider = new BattleDayProvider(6,
                Clock.fixed(Instant.parse("2026-01-01T06:00:00Z"), ZoneOffset.UTC));

        Assertions.assertEquals(LocalDate.of(2026, 1, 1), provider.currentDay());
    }

    @Test
    @DisplayName("При начале суток в полночь всегда возвращает текущую дату")
    void returnsCurrentDateWhenDayStartsAtMidnight() {
        BattleDayProvider provider = new BattleDayProvider(0,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

        Assertions.assertEquals(LocalDate.of(2026, 1, 1), provider.currentDay());
    }

    @Test
    @DisplayName("Проверяет час начала суток и часы")
    void validatesConstructorArguments() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new BattleDayProvider(-1, Clock.systemUTC()));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new BattleDayProvider(24, Clock.systemUTC()));
        Assertions.assertThrows(NullPointerException.class,
                () -> new BattleDayProvider(0, null));
    }
}
