package com.avengers.cardgame.service;

import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRewards;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Отчёт о завершённом бое для показа игроку и уведомления защищающегося.
 * <p>
 * Для боя с ботом {@code pvp} равно {@code false}, у соперника
 * {@code userId} и {@code rating} равны нулю, а {@code opponentRewards}
 * пусты.
 *
 * @param pvp               признак PvP-боя; {@code false} — бой с ботом
 * @param opponent          соперник или бот
 * @param result            результат боя
 * @param playerWon         признак победы игрока, за которого построен отчёт
 * @param rewards           награды игрока
 * @param opponentRewards   награды соперника; для бота пусты
 * @param dailyRewardsUsed  использовано награждаемых боёв за сутки
 * @param dailyRewardsLimit суточный лимит награждаемых боёв; {@code 0} — не применяется
 */
public record BattleReport(
        boolean pvp,
        @NotNull BattleOpponent opponent,
        @NotNull BattleResult result,
        boolean playerWon,
        @NotNull BattleRewards rewards,
        @NotNull BattleRewards opponentRewards,
        int dailyRewardsUsed,
        int dailyRewardsLimit
) {

    /**
     * Создаёт отчёт с проверкой инвариантов.
     *
     * @throws NullPointerException     если соперник, результат или награды равны {@code null}
     * @throws IllegalArgumentException если счётчики отрицательные
     */
    public BattleReport {
        Objects.requireNonNull(opponent, "Opponent must not be null");
        Objects.requireNonNull(result, "Battle result must not be null");
        Objects.requireNonNull(rewards, "Battle rewards must not be null");
        Objects.requireNonNull(opponentRewards, "Opponent rewards must not be null");
        if (dailyRewardsUsed < 0) {
            throw new IllegalArgumentException("Daily rewards used must be non-negative");
        }
        if (dailyRewardsLimit < 0) {
            throw new IllegalArgumentException("Daily rewards limit must be non-negative");
        }
    }
}
