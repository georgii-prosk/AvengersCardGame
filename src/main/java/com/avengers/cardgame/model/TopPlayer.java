package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Игрок в рейтинговом топе.
 *
 * @param place  место в топе, начиная с 1
 * @param userId идентификатор игрока
 * @param name   отображаемое имя
 * @param rating текущий рейтинг
 */
public record TopPlayer(int place, long userId, @NotNull String name, int rating) {

    /**
     * Создаёт запись о месте в топе с проверкой инвариантов.
     *
     * @throws NullPointerException     если имя равно {@code null}
     * @throws IllegalArgumentException если место не положительное,
     *                                  имя пустое или рейтинг отрицательный
     */
    public TopPlayer {
        if (place <= 0) {
            throw new IllegalArgumentException("Place must be positive");
        }
        Objects.requireNonNull(name, "Player name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Player name must not be blank");
        }
        if (rating < 0) {
            throw new IllegalArgumentException("Rating must be non-negative");
        }
    }
}
