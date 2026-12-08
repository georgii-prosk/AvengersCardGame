package com.avengers.cardgame.service;

import com.avengers.cardgame.config.BattleConfig;
import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.service.impl.BattleRewardsPolicyImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

/**
 * Тесты для {@link BattleRewardsPolicyImpl}.
 */
class BattleRewardsPolicyTest {

    private static final long ATTACKER_ID = 1L;
    private static final long DEFENDER_ID = 2L;
    private static final LocalDate BATTLE_DAY = LocalDate.of(2026, 1, 1);

    private BattleConfig config;
    private BattleRewardsPolicy policy;
    private BotLevelConfig botLevel;

    @BeforeEach
    void setUp() {
        config = BattleConfig.defaults();
        policy = new BattleRewardsPolicyImpl(config);
        botLevel = new BotLevelConfig(
                "Bot", HeroRarity.COMMON, HeroRarity.RARE, 15, 4);
    }

    @Test
    @DisplayName("Награждает атакующего за победу и повышает рейтинг")
    void rewardsAttackerForWin() {
        PvpSettlement settlement = policy.settlePvp(
                state(ATTACKER_ID, BATTLE_DAY, 0, 0),
                state(DEFENDER_ID, BATTLE_DAY, 0, 0),
                true,
                BATTLE_DAY);

        Assertions.assertEquals(ATTACKER_ID, settlement.attackerId());
        Assertions.assertEquals(DEFENDER_ID, settlement.defenderId());
        Assertions.assertTrue(settlement.attackerWon());
        Assertions.assertEquals(
                new BattleRewards(100, 25, false), settlement.attackerRewards());
        Assertions.assertEquals(BattleRewards.none(), settlement.defenderRewards());
        Assertions.assertEquals(config.initialRating(), settlement.initialRating());
    }

    @Test
    @DisplayName("Награждает атакующего за поражение и понижает рейтинг")
    void rewardsAttackerForLoss() {
        PvpSettlement settlement = policy.settlePvp(
                state(ATTACKER_ID, BATTLE_DAY, 0, 0),
                state(DEFENDER_ID, BATTLE_DAY, 0, 0),
                false,
                BATTLE_DAY);

        Assertions.assertEquals(
                new BattleRewards(20, -15, false), settlement.attackerRewards());
        Assertions.assertEquals(
                new BattleRewards(30, 10, false), settlement.defenderRewards());
    }

    @Test
    @DisplayName("Лимит отменяет валюту атакующего, но не изменение рейтинга")
    void dailyLimitStopsGemsButNotRating() {
        PvpSettlement win = policy.settlePvp(
                state(ATTACKER_ID, BATTLE_DAY, config.dailyPvpRewardLimit(), 0),
                state(DEFENDER_ID, BATTLE_DAY, 0, 0),
                true,
                BATTLE_DAY);
        PvpSettlement loss = policy.settlePvp(
                state(ATTACKER_ID, BATTLE_DAY, config.dailyPvpRewardLimit(), 0),
                state(DEFENDER_ID, BATTLE_DAY, 0, 0),
                false,
                BATTLE_DAY);

        Assertions.assertEquals(
                new BattleRewards(0, 25, true), win.attackerRewards());
        Assertions.assertEquals(
                new BattleRewards(0, -15, true), loss.attackerRewards());
    }

    @Test
    @DisplayName("Награда защищающегося не входит в лимит атакующего")
    void defenderRewardIsNotLimitedByAttacker() {
        PvpSettlement settlement = policy.settlePvp(
                state(ATTACKER_ID, BATTLE_DAY, config.dailyPvpRewardLimit(), 0),
                state(DEFENDER_ID, BATTLE_DAY, 0, 0),
                false,
                BATTLE_DAY);

        Assertions.assertEquals(0, settlement.attackerRewards().gems());
        Assertions.assertTrue(settlement.attackerRewards().dailyLimitReached());
        Assertions.assertEquals(
                new BattleRewards(30, 10, false), settlement.defenderRewards());
    }

    @Test
    @DisplayName("Счётчик атак прошлого игрового дня не расходует лимит")
    void resetsAttackCounterForAnotherDay() {
        PvpSettlement settlement = policy.settlePvp(
                state(ATTACKER_ID, BATTLE_DAY.minusDays(1),
                        config.dailyPvpRewardLimit(), 0),
                state(DEFENDER_ID, BATTLE_DAY, 0, 0),
                true,
                BATTLE_DAY);

        Assertions.assertEquals(100, settlement.attackerRewards().gems());
        Assertions.assertFalse(settlement.attackerRewards().dailyLimitReached());
    }

    @Test
    @DisplayName("Начисляет награду за победу над ботом в пределах лимита")
    void rewardsBotWinWithinLimit() {
        BotBattleSettlement settlement = policy.settleBot(
                state(ATTACKER_ID, BATTLE_DAY, 0, config.dailyBotRewardLimit() - 1),
                botLevel,
                true,
                BATTLE_DAY);

        Assertions.assertEquals(
                new BattleRewards(15, 0, false), settlement.rewards());
        Assertions.assertTrue(settlement.playerWon());
        Assertions.assertEquals(config.initialRating(), settlement.initialRating());
    }

    @Test
    @DisplayName("Не начисляет награду за победу над ботом при исчерпанном лимите")
    void stopsBotWinRewardAtLimit() {
        BotBattleSettlement settlement = policy.settleBot(
                state(ATTACKER_ID, BATTLE_DAY, 0, config.dailyBotRewardLimit()),
                botLevel,
                true,
                BATTLE_DAY);

        Assertions.assertEquals(
                new BattleRewards(0, 0, true), settlement.rewards());
    }

    @Test
    @DisplayName("Начисляет утешительную награду за поражение от бота")
    void rewardsBotLossWithConsolationGems() {
        BotBattleSettlement settlement = policy.settleBot(
                state(ATTACKER_ID, BATTLE_DAY, 0, config.dailyBotRewardLimit()),
                botLevel,
                false,
                BATTLE_DAY);

        Assertions.assertEquals(
                new BattleRewards(4, 0, false), settlement.rewards());
        Assertions.assertFalse(settlement.playerWon());
    }

    @Test
    @DisplayName("Счётчик побед над ботами прошлого дня не расходует лимит")
    void resetsBotWinsForAnotherDay() {
        BotBattleSettlement settlement = policy.settleBot(
                state(ATTACKER_ID, BATTLE_DAY.minusDays(1),
                        0, config.dailyBotRewardLimit()),
                botLevel,
                true,
                BATTLE_DAY);

        Assertions.assertEquals(15, settlement.rewards().gems());
        Assertions.assertFalse(settlement.rewards().dailyLimitReached());
    }

    @Test
    @SuppressWarnings("DataFlowIssue")
    @DisplayName("Не принимает null вместо конфигурации")
    void rejectsNullConfig() {
        Assertions.assertThrows(NullPointerException.class,
                () -> new BattleRewardsPolicyImpl(null));
    }

    private PlayerBattleState state(long userId, LocalDate day, int attacks, int botWins) {
        return new PlayerBattleState(userId, 1000, 0, 0, day, attacks, botWins);
    }
}
