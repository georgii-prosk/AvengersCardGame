package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Итог боя с ботом, применяемый к игроку одной транзакцией.
 * <p>
 * Бой с ботом не меняет рейтинг и статистику PvP. Суточный счётчик
 * награждённых побед увеличивается, только если победа была награждена.
 *
 * @param userId        идентификатор игрока
 * @param playerWon     признак победы игрока
 * @param rewards       награды игрока
 * @param battleDay     игровые сутки, к которым относятся счётчики
 * @param initialRating рейтинг для создаваемой записи игрока без боёв
 */
public record BotBattleSettlement(
        long userId,
        boolean playerWon,
        @NotNull BattleRewards rewards,
        @NotNull LocalDate battleDay,
        int initialRating
) {

    /**
     * Создаёт итог боя с проверкой инвариантов.
     *
     * @throws NullPointerException     если награды или игровые сутки равны {@code null}
     * @throws IllegalArgumentException если начальный рейтинг отрицательный
     */
    public BotBattleSettlement {
        Objects.requireNonNull(rewards, "Battle rewards must not be null");
        Objects.requireNonNull(battleDay, "Battle day must not be null");
        if (initialRating < 0) {
            throw new IllegalArgumentException("Initial rating must be non-negative");
        }
    }
}
