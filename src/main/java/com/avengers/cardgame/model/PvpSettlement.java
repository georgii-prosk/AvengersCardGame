package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Итог PvP-боя, применяемый к обоим игрокам одной транзакцией.
 * <p>
 * Содержит уже рассчитанные награды и изменения рейтинга. Репозиторий
 * только применяет их, не зная конфигурации и правил начисления.
 *
 * @param attackerId      идентификатор атакующего
 * @param defenderId      идентификатор защищающегося
 * @param attackerWon     признак победы атакующего
 * @param attackerRewards награды атакующего
 * @param defenderRewards награды защищающегося
 * @param battleDay       игровые сутки, к которым относятся счётчики
 * @param initialRating   рейтинг для создаваемой записи игрока без боёв
 * @param countsTowardDailyLimit признак учёта боя в суточном счётчике атак
 */
public record PvpSettlement(
        long attackerId,
        long defenderId,
        boolean attackerWon,
        @NotNull BattleRewards attackerRewards,
        @NotNull BattleRewards defenderRewards,
        @NotNull LocalDate battleDay,
        int initialRating,
        boolean countsTowardDailyLimit
) {

    /**
     * Создаёт итог боя, учитываемый в суточном счётчике атак.
     *
     * @param attackerId      идентификатор атакующего
     * @param defenderId      идентификатор защищающегося
     * @param attackerWon     признак победы атакующего
     * @param attackerRewards награды атакующего
     * @param defenderRewards награды защищающегося
     * @param battleDay       игровые сутки, к которым относятся счётчики
     * @param initialRating   рейтинг для создаваемой записи игрока без боёв
     */
    public PvpSettlement(
            long attackerId,
            long defenderId,
            boolean attackerWon,
            @NotNull BattleRewards attackerRewards,
            @NotNull BattleRewards defenderRewards,
            @NotNull LocalDate battleDay,
            int initialRating
    ) {
        this(attackerId, defenderId, attackerWon, attackerRewards, defenderRewards,
                battleDay, initialRating, true);
    }

    /**
     * Создаёт итог боя с проверкой инвариантов.
     *
     * @throws NullPointerException     если награды или игровые сутки равны {@code null}
     * @throws IllegalArgumentException если атакующий и защищающийся — один и тот же игрок
     *                                  или начальный рейтинг отрицательный
     */
    public PvpSettlement {
        if (attackerId == defenderId) {
            throw new IllegalArgumentException("Attacker and defender must differ");
        }
        Objects.requireNonNull(attackerRewards, "Attacker rewards must not be null");
        Objects.requireNonNull(defenderRewards, "Defender rewards must not be null");
        Objects.requireNonNull(battleDay, "Battle day must not be null");
        if (initialRating < 0) {
            throw new IllegalArgumentException("Initial rating must be non-negative");
        }
    }
}
