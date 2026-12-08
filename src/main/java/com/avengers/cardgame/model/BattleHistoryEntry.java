package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Запись истории боя.
 *
 * @param attackerId      идентификатор атакующего
 * @param defenderId      идентификатор защищающегося; {@code null} для боя с ботом
 * @param bot             признак боя с ботом
 * @param opponentName    имя соперника или бота
 * @param battleDay       игровые сутки боя
 * @param occurredAt      момент завершения боя
 * @param playerWon       признак победы игрока, за которого сохранена запись
 * @param attackerRewards награды атакующего
 * @param defenderRewards награды защищающегося
 * @param attackerDeck    снимок колоды атакующего
 * @param defenderDeck    снимок колоды защищающегося или бота
 */
public record BattleHistoryEntry(
        long attackerId,
        @Nullable Long defenderId,
        boolean bot,
        @NotNull String opponentName,
        @NotNull LocalDate battleDay,
        @NotNull Instant occurredAt,
        boolean playerWon,
        @NotNull BattleRewards attackerRewards,
        @NotNull BattleRewards defenderRewards,
        @NotNull List<Hero> attackerDeck,
        @NotNull List<Hero> defenderDeck
) {

    /**
     * Создаёт запись истории с проверкой инвариантов.
     *
     * @throws NullPointerException     если обязательное поле равно {@code null}
     * @throws IllegalArgumentException если имя пустое, колода не из трёх карточек
     *                                  или бот указан вместе с защищающимся
     */
    public BattleHistoryEntry {
        if (bot && defenderId != null) {
            throw new IllegalArgumentException("Bot battle must not have a defender id");
        }
        if (!bot && defenderId == null) {
            throw new IllegalArgumentException("PvP battle must have a defender id");
        }
        Objects.requireNonNull(opponentName, "Opponent name must not be null");
        if (opponentName.isBlank()) {
            throw new IllegalArgumentException("Opponent name must not be blank");
        }
        Objects.requireNonNull(battleDay, "Battle day must not be null");
        Objects.requireNonNull(occurredAt, "Occurred at must not be null");
        Objects.requireNonNull(attackerRewards, "Attacker rewards must not be null");
        Objects.requireNonNull(defenderRewards, "Defender rewards must not be null");
        Objects.requireNonNull(attackerDeck, "Attacker deck must not be null");
        Objects.requireNonNull(defenderDeck, "Defender deck must not be null");
        if (attackerDeck.size() != Deck.SLOT_COUNT || defenderDeck.size() != Deck.SLOT_COUNT) {
            throw new IllegalArgumentException(
                    "Both decks must contain exactly " + Deck.SLOT_COUNT + " heroes");
        }
        attackerDeck = List.copyOf(attackerDeck);
        defenderDeck = List.copyOf(defenderDeck);
    }

    /**
     * Проверяет, были ли за бой начислены валюта или рейтинг.
     *
     * @return {@code true}, если бой был награждён
     */
    public boolean rewarded() {
        return attackerRewards.gems() > 0
                || attackerRewards.ratingDelta() != 0
                || defenderRewards.gems() > 0
                || defenderRewards.ratingDelta() != 0;
    }
}
