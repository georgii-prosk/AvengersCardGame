package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.config.BattleConfig;
import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.service.BattleRewardsPolicy;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Реализация {@link BattleRewardsPolicy} на основе {@link BattleConfig}.
 * <p>
 * Суточные счётчики состояния, относящиеся к другому игровому дню,
 * считаются равными нулю. Награда защищающегося в PvP и награда
 * за поражение от бота не входят в суточные лимиты.
 */
public class BattleRewardsPolicyImpl implements BattleRewardsPolicy {

    private final BattleConfig config;

    /**
     * @param config настройки боёв
     */
    public BattleRewardsPolicyImpl(@NotNull BattleConfig config) {
        this.config = Objects.requireNonNull(config, "Battle config must not be null");
    }

    @Override
    public @NotNull PvpSettlement settlePvp(
            @NotNull PlayerBattleState attacker,
            @NotNull PlayerBattleState defender,
            boolean attackerWon,
            @NotNull LocalDate battleDay
    ) {
        Objects.requireNonNull(attacker, "Attacker state must not be null");
        Objects.requireNonNull(defender, "Defender state must not be null");
        Objects.requireNonNull(battleDay, "Battle day must not be null");

        int attacksToday = attacksToday(attacker, battleDay);
        BattleRewards attackerRewards = attackerRewards(attackerWon, attacksToday);
        BattleRewards defenderRewards = defenderRewards(attackerWon);

        return new PvpSettlement(
                attacker.userId(),
                defender.userId(),
                attackerWon,
                attackerRewards,
                defenderRewards,
                battleDay,
                config.initialRating()
        );
    }

    /**
     * Рассчитывает награды атакующего с учётом суточного лимита.
     *
     * @param attackerWon признак победы атакующего
     * @param attacksToday количество PvP-атак за сутки
     * @return награды атакующего
     */
    private BattleRewards attackerRewards(boolean attackerWon, int attacksToday) {
        boolean withinLimit = attacksToday < config.dailyPvpRewardLimit();
        int baseGems = attackerWon
                ? config.pvpAttackWinGems()
                : config.pvpAttackLossGems();
        return new BattleRewards(
                withinLimit ? baseGems : 0,
                attackerWon ? config.pvpWinRating() : config.pvpLossRating(),
                !withinLimit && baseGems > 0);
    }

    /**
     * Рассчитывает награды защищающегося.
     *
     * @param attackerWon признак победы атакующего
     * @return награды защищающегося
     */
    private BattleRewards defenderRewards(boolean attackerWon) {
        return attackerWon
                ? BattleRewards.none()
                : new BattleRewards(
                        config.pvpDefenseWinGems(),
                        config.pvpDefenseWinRating(),
                        false);
    }

    @Override
    public @NotNull BotBattleSettlement settleBot(
            @NotNull PlayerBattleState playerState,
            @NotNull BotLevelConfig level,
            boolean playerWon,
            @NotNull LocalDate battleDay
    ) {
        Objects.requireNonNull(playerState, "Player state must not be null");
        Objects.requireNonNull(level, "Bot level must not be null");
        Objects.requireNonNull(battleDay, "Battle day must not be null");

        BattleRewards rewards;
        if (playerWon) {
            int botWinsToday = botWinsToday(playerState, battleDay);
            boolean withinLimit = botWinsToday < config.dailyBotRewardLimit();
            rewards = new BattleRewards(
                    withinLimit ? level.winGems() : 0,
                    0,
                    !withinLimit && level.winGems() > 0
            );
        } else {
            rewards = new BattleRewards(level.lossGems(), 0, false);
        }

        return new BotBattleSettlement(
                playerState.userId(),
                playerWon,
                rewards,
                battleDay,
                config.initialRating()
        );
    }

    private int attacksToday(PlayerBattleState state, LocalDate battleDay) {
        return state.battleDay().equals(battleDay) ? state.attacksToday() : 0;
    }

    private int botWinsToday(PlayerBattleState state, LocalDate battleDay) {
        return state.battleDay().equals(battleDay) ? state.botWinsToday() : 0;
    }
}
