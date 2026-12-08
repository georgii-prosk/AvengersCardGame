package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Результат боя: три раунда в порядке слотов.
 * <p>
 * Счёт и победитель не хранятся отдельно, а выводятся из раундов.
 *
 * @param rounds результаты раундов
 */
public record BattleResult(@NotNull List<BattleRound> rounds) {

    /** Количество раундов в бою. */
    public static final int ROUND_COUNT = Deck.SLOT_COUNT;

    /**
     * Создаёт результат боя с проверкой инвариантов.
     *
     * @throws NullPointerException     если список раундов равен {@code null}
     *                                  или содержит {@code null}
     * @throws IllegalArgumentException если раундов не три или их слоты
     *                                  не совпадают с порядком 1–3
     */
    public BattleResult {
        Objects.requireNonNull(rounds, "Battle rounds must not be null");
        if (rounds.size() != ROUND_COUNT) {
            throw new IllegalArgumentException("Battle must contain exactly " + ROUND_COUNT + " rounds");
        }
        for (int index = 0; index < ROUND_COUNT; index++) {
            BattleRound round = Objects.requireNonNull(rounds.get(index),
                    "Battle round must not be null");
            if (round.slot() != index + 1) {
                throw new IllegalArgumentException("Battle rounds must follow slot order");
            }
        }
        rounds = List.copyOf(rounds);
    }

    /**
     * Возвращает количество раундов, выигранных атакующим.
     *
     * @return число побед атакующего
     */
    public int attackerWins() {
        return (int) rounds.stream()
                .filter(round -> round.winner() == BattleSide.ATTACKER)
                .count();
    }

    /**
     * Возвращает количество раундов, выигранных защищающимся.
     *
     * @return число побед защищающегося
     */
    public int defenderWins() {
        return ROUND_COUNT - attackerWins();
    }

    /**
     * Возвращает победителя боя.
     * <p>
     * Ничьей быть не может: раундов нечётное количество, и каждый
     * раунд имеет победителя.
     *
     * @return сторона, выигравшая бой
     */
    public @NotNull BattleSide winner() {
        int attackerWins = attackerWins();
        int defenderWins = defenderWins();
        if (attackerWins == defenderWins) {
            throw new IllegalStateException("Battle result cannot be a tie");
        }
        return attackerWins > defenderWins ? BattleSide.ATTACKER : BattleSide.DEFENDER;
    }
}
