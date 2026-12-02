package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Игрок, доступный как соперник для PvP-боя.
 *
 * @param userId идентификатор игрока
 * @param name   отображаемое имя
 * @param rating текущий рейтинг
 */
public record BattleOpponent(long userId, @NotNull String name, int rating) {

    /**
     * Создаёт запись о сопернике с проверкой инвариантов.
     *
     * @throws NullPointerException     если имя равно {@code null}
     * @throws IllegalArgumentException если имя пустое или рейтинг отрицательный
     */
    public BattleOpponent {
        Objects.requireNonNull(name, "Opponent name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Opponent name must not be blank");
        }
        if (rating < 0) {
            throw new IllegalArgumentException("Rating must be non-negative");
        }
    }
}
