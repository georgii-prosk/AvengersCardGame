package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.dto.BattleReport;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Собирает отчёты о завершённых боях.
 */
public class BattleReportFactory {

    private static final long BOT_OPPONENT_ID = 0L;

    private final int dailyPvpRewardLimit;
    private final int dailyBotRewardLimit;

    /**
     * @param dailyPvpRewardLimit суточный лимит награждаемых PvP-атак
     * @param dailyBotRewardLimit суточный лимит награждаемых побед над ботами
     */
    public BattleReportFactory(int dailyPvpRewardLimit, int dailyBotRewardLimit) {
        if (dailyPvpRewardLimit < 0 || dailyBotRewardLimit < 0) {
            throw new IllegalArgumentException("Daily reward limits must be non-negative");
        }
        this.dailyPvpRewardLimit = dailyPvpRewardLimit;
        this.dailyBotRewardLimit = dailyBotRewardLimit;
    }

    /**
     * Собирает отчёт о PvP-бое.
     *
     * @param opponent      соперник
     * @param result        результат боя
     * @param settlement    применённый итог боя
     * @param attackerState состояние атакующего до боя
     * @return отчёт о бое
     */
    public @NotNull BattleReport pvp(
            @NotNull BattleOpponent opponent,
            @NotNull BattleResult result,
            @NotNull PvpSettlement settlement,
            @NotNull PlayerBattleState attackerState
    ) {
        Objects.requireNonNull(opponent, "Opponent must not be null");
        Objects.requireNonNull(result, "Battle result must not be null");
        Objects.requireNonNull(settlement, "PvP settlement must not be null");
        Objects.requireNonNull(attackerState, "Attacker state must not be null");

        return new BattleReport(
                true,
                opponent,
                result,
                settlement.attackerWon(),
                settlement.attackerRewards(),
                settlement.defenderRewards(),
                pvpDailyUsed(attackerState, settlement),
                dailyPvpRewardLimit
        );
    }

    /**
     * Собирает отчёт о бое с ботом.
     *
     * @param level      настройки уровня бота
     * @param result     результат боя
     * @param settlement применённый итог боя
     * @param playerState состояние игрока до боя
     * @return отчёт о бое
     */
    public @NotNull BattleReport bot(
            @NotNull BotLevelConfig level,
            @NotNull BattleResult result,
            @NotNull BotBattleSettlement settlement,
            @NotNull PlayerBattleState playerState
    ) {
        Objects.requireNonNull(level, "Bot level must not be null");
        Objects.requireNonNull(result, "Battle result must not be null");
        Objects.requireNonNull(settlement, "Bot settlement must not be null");
        Objects.requireNonNull(playerState, "Player state must not be null");

        return new BattleReport(
                false,
                new BattleOpponent(BOT_OPPONENT_ID, level.name(), 0),
                result,
                settlement.playerWon(),
                settlement.rewards(),
                BattleRewards.none(),
                botDailyUsed(playerState, settlement),
                dailyBotRewardLimit
        );
    }

    private int pvpDailyUsed(PlayerBattleState attackerState, PvpSettlement settlement) {
        if (dailyPvpRewardLimit == 0) {
            return 0;
        }
        int increment = settlement.countsTowardDailyLimit() ? 1 : 0;
        return Math.min(attackerState.attacksToday() + increment, dailyPvpRewardLimit);
    }

    private int botDailyUsed(PlayerBattleState state, BotBattleSettlement settlement) {
        if (dailyBotRewardLimit == 0) {
            return 0;
        }
        boolean rewardedWin = settlement.playerWon() && settlement.rewards().gems() > 0;
        int used = state.botWinsToday() + (rewardedWin ? 1 : 0);
        return Math.min(used, dailyBotRewardLimit);
    }
}
