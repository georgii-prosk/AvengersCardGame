package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Боевое состояние игрока: рейтинг, статистика и суточные счётчики.
 * <p>
 * Счётчики {@code attacksToday} и {@code botWinsToday} относятся
 * к игровым суткам {@code battleDay}. При смене суток они считаются
 * равными нулю.
 *
 * @param userId       идентификатор игрока
 * @param rating       текущий рейтинг
 * @param wins         количество побед в PvP
 * @param losses       количество поражений в PvP
 * @param battleDay    игровые сутки, к которым относятся счётчики
 * @param attacksToday количество PvP-атак за сутки
 * @param botWinsToday количество награждённых побед над ботами за сутки
 */
public record PlayerBattleState(
        long userId,
        int rating,
        int wins,
        int losses,
        @NotNull LocalDate battleDay,
        int attacksToday,
        int botWinsToday
) {

    /**
     * Создаёт боевое состояние с проверкой инвариантов.
     *
     * @throws NullPointerException     если {@code battleDay} равен {@code null}
     * @throws IllegalArgumentException если рейтинг, статистика или счётчики отрицательные
     */
    public PlayerBattleState {
        if (rating < 0) {
            throw new IllegalArgumentException("Rating must be non-negative");
        }
        if (wins < 0) {
            throw new IllegalArgumentException("Wins must be non-negative");
        }
        if (losses < 0) {
            throw new IllegalArgumentException("Losses must be non-negative");
        }
        Objects.requireNonNull(battleDay, "Battle day must not be null");
        if (attacksToday < 0) {
            throw new IllegalArgumentException("Attacks today must be non-negative");
        }
        if (botWinsToday < 0) {
            throw new IllegalArgumentException("Bot wins today must be non-negative");
        }
    }
}
