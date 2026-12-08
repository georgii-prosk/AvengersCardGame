package com.avengers.cardgame.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Определяет текущие игровые сутки боя.
 * <p>
 * Сутки начинаются в заданный час UTC: до этого часа используется
 * предыдущая календарная дата.
 */
public class BattleDayProvider {

    private final int dayStartHour;
    private final Clock clock;

    /**
     * @param dayStartHour час UTC, с которого начинаются игровые сутки (0–23)
     * @param clock        источник времени
     */
    public BattleDayProvider(int dayStartHour, Clock clock) {
        if (dayStartHour < 0 || dayStartHour > 23) {
            throw new IllegalArgumentException("Battle day start hour must be between 0 and 23");
        }
        this.dayStartHour = dayStartHour;
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
    }

    /**
     * Возвращает текущие игровые сутки.
     *
     * @return дата игровых суток
     */
    public LocalDate currentDay() {
        LocalDateTime now = LocalDateTime.now(clock);
        return now.getHour() < dayStartHour
                ? now.toLocalDate().minusDays(1)
                : now.toLocalDate();
    }
}
