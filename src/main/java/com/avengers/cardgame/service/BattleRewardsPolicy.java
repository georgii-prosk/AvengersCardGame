package com.avengers.cardgame.service;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;

/**
 * Политика наград и рейтинга за бои.
 * <p>
 * Рассчитывает награды и изменения рейтинга с учётом суточных лимитов.
 * Репозиторий только применяет готовый итог, не зная конфигурации.
 */
public interface BattleRewardsPolicy {

    /**
     * Рассчитывает итог PvP-боя для обоих игроков.
     * <p>
     * Атакующий получает валюту только за первые атаки суток в пределах
     * лимита; поражение тоже расходует слот. Награда защищающегося
     * в лимит не входит. Рейтинг меняется независимо от лимита.
     *
     * @param attacker   состояние атакующего
     * @param defender   состояние защищающегося
     * @param attackerWon признак победы атакующего
     * @param battleDay  игровые сутки боя
     * @return итог боя для применения в транзакции
     */
    @NotNull PvpSettlement settlePvp(
            @NotNull PlayerBattleState attacker,
            @NotNull PlayerBattleState defender,
            boolean attackerWon,
            @NotNull LocalDate battleDay);

    /**
     * Рассчитывает итог боя с ботом для игрока.
     * <p>
     * Валюта начисляется только за победу в пределах суточного лимита.
     * Рейтинг и статистика PvP не меняются.
     *
     * @param playerState состояние игрока
     * @param level       настройки уровня бота
     * @param playerWon   признак победы игрока
     * @param battleDay   игровые сутки боя
     * @return итог боя для применения в транзакции
     */
    @NotNull BotBattleSettlement settleBot(
            @NotNull PlayerBattleState playerState,
            @NotNull BotLevelConfig level,
            boolean playerWon,
            @NotNull LocalDate battleDay);
}
