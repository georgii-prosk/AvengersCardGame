package com.avengers.cardgame.service;

import com.avengers.cardgame.config.BotLevelConfig;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Условия предстоящего боя с ботом, показываемые на экране подтверждения.
 *
 * @param level           настройки уровня бота
 * @param winGems         награда за победу, заданная для уровня
 * @param dailyWinsUsed   использовано награждённых побед над ботами за сутки
 * @param dailyWinsLimit  суточный лимит награждённых побед над ботами
 */
public record BotBattlePreview(
        @NotNull BotLevelConfig level,
        int winGems,
        int dailyWinsUsed,
        int dailyWinsLimit
) {

    /**
     * Создаёт описание боя с проверкой инвариантов.
     *
     * @throws NullPointerException     если настройки уровня равны {@code null}
     * @throws IllegalArgumentException если награда или счётчики отрицательные
     */
    public BotBattlePreview {
        Objects.requireNonNull(level, "Bot level must not be null");
        if (winGems < 0) {
            throw new IllegalArgumentException("Win gems must be non-negative");
        }
        if (dailyWinsUsed < 0) {
            throw new IllegalArgumentException("Daily wins used must be non-negative");
        }
        if (dailyWinsLimit < 0) {
            throw new IllegalArgumentException("Daily wins limit must be non-negative");
        }
    }

    /**
     * Проверяет, будет ли победа награждена.
     *
     * @return {@code true}, если суточный лимит ещё не исчерпан
     */
    public boolean rewardAvailable() {
        return dailyWinsUsed < dailyWinsLimit;
    }
}
