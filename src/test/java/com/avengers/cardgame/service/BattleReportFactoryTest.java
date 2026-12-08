package com.avengers.cardgame.service;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BattleRound;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.service.impl.BattleReportFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

/**
 * Тесты для {@link BattleReportFactory}.
 */
class BattleReportFactoryTest {

    private static final long USER_ID = 1L;
    private static final long OPPONENT_ID = 2L;
    private static final LocalDate BATTLE_DAY = LocalDate.of(2026, 1, 1);
    private static final Hero HERO = new Hero(
            1L, "Hero", HeroRarity.COMMON, 10, 10, 10, "");

    @Test
    @DisplayName("Ограничивает счётчик PvP-атак суточным лимитом")
    void capsPvpDailyUsed() {
        BattleReportFactory factory = new BattleReportFactory(10, 5);

        BattleReport report = factory.pvp(
                new BattleOpponent(OPPONENT_ID, "Opponent", 1000),
                result(),
                pvpSettlement(new BattleRewards(100, 25, false)),
                state(20, 0));

        Assertions.assertEquals(10, report.dailyRewardsUsed());
        Assertions.assertEquals(10, report.dailyRewardsLimit());
        Assertions.assertTrue(report.pvp());
        Assertions.assertTrue(report.playerWon());
    }

    @Test
    @DisplayName("Возвращает ноль использованных PvP-наград при нулевом лимите")
    void returnsZeroPvpUsedWithoutLimit() {
        BattleReportFactory factory = new BattleReportFactory(0, 5);

        BattleReport report = factory.pvp(
                new BattleOpponent(OPPONENT_ID, "Opponent", 1000),
                result(),
                pvpSettlement(new BattleRewards(0, 25, true)),
                state(4, 0));

        Assertions.assertEquals(0, report.dailyRewardsUsed());
        Assertions.assertEquals(0, report.dailyRewardsLimit());
    }

    @Test
    @DisplayName("Не увеличивает счётчик атак для боя вне суточного лимита")
    void doesNotIncreaseUsedForUncountedBattle() {
        BattleReportFactory factory = new BattleReportFactory(10, 5);
        PvpSettlement settlement = new PvpSettlement(
                USER_ID, OPPONENT_ID, true,
                BattleRewards.none(), BattleRewards.none(),
                BATTLE_DAY, 1000, false);

        BattleReport report = factory.pvp(
                new BattleOpponent(OPPONENT_ID, "Opponent", 1000),
                result(),
                settlement,
                state(4, 0));

        Assertions.assertEquals(4, report.dailyRewardsUsed());
    }

    @Test
    @DisplayName("Засчитывает награждённую победу над ботом в лимит")
    void countsRewardedBotWin() {
        BattleReportFactory factory = new BattleReportFactory(10, 5);

        BattleReport report = factory.bot(
                botLevel(),
                result(),
                botSettlement(true, new BattleRewards(15, 0, false)),
                state(0, 2));

        Assertions.assertEquals(3, report.dailyRewardsUsed());
        Assertions.assertEquals(5, report.dailyRewardsLimit());
        Assertions.assertFalse(report.pvp());
        Assertions.assertEquals(0, report.opponent().userId());
    }

    @Test
    @DisplayName("Не засчитывает поражение от бота в лимит побед")
    void doesNotCountBotLossWithConsolationGems() {
        BattleReportFactory factory = new BattleReportFactory(10, 5);

        BattleReport report = factory.bot(
                botLevel(),
                result(),
                botSettlement(false, new BattleRewards(4, 0, false)),
                state(0, 2));

        Assertions.assertEquals(2, report.dailyRewardsUsed());
    }

    @Test
    @DisplayName("Не засчитывает победу без награды в лимит побед")
    void doesNotCountUnrewardedBotWin() {
        BattleReportFactory factory = new BattleReportFactory(10, 5);

        BattleReport report = factory.bot(
                botLevel(),
                result(),
                botSettlement(true, new BattleRewards(0, 0, true)),
                state(0, 2));

        Assertions.assertEquals(2, report.dailyRewardsUsed());
    }

    @Test
    @DisplayName("Проверяет неотрицательность лимитов")
    void validatesLimits() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new BattleReportFactory(-1, 5));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new BattleReportFactory(10, -1));
    }

    private BattleResult result() {
        return new BattleResult(List.of(
                new BattleRound(1, HERO, HERO, BattleSide.ATTACKER),
                new BattleRound(2, HERO, HERO, BattleSide.ATTACKER),
                new BattleRound(3, HERO, HERO, BattleSide.DEFENDER)));
    }

    private PvpSettlement pvpSettlement(BattleRewards rewards) {
        return new PvpSettlement(
                USER_ID, OPPONENT_ID, true, rewards, BattleRewards.none(),
                BATTLE_DAY, 1000);
    }

    private BotBattleSettlement botSettlement(boolean won, BattleRewards rewards) {
        return new BotBattleSettlement(USER_ID, won, rewards, BATTLE_DAY, 1000);
    }

    private PlayerBattleState state(int attacksToday, int botWinsToday) {
        return new PlayerBattleState(
                USER_ID, 1000, 0, 0, BATTLE_DAY, attacksToday, botWinsToday);
    }

    private BotLevelConfig botLevel() {
        return new BotLevelConfig(
                "Bot", HeroRarity.COMMON, HeroRarity.COMMON, 15, 4);
    }
}
