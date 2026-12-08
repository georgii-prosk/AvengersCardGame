package com.avengers.cardgame.repository;

import com.avengers.cardgame.model.BattleHistoryEntry;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Optional;

/**
 * Репозиторий истории боёв и ограничений на частоту наград.
 */
public interface BattleHistoryRepository {

    /**
     * Сохраняет запись о завершённом бое.
     *
     * @param entry запись истории
     */
    void record(@NotNull BattleHistoryEntry entry);

    /**
     * Возвращает время последнего боя, начатого игроком.
     *
     * @param userId идентификатор игрока
     * @return время последнего боя, если бои были
     */
    @NotNull Optional<Instant> findLastBattleAt(long userId);

    /**
     * Проверяет, была ли недавно награждена пара игроков.
     * <p>
     * Учитываются бои в обе стороны: если игрок А недавно награждён
     * за бой с игроком Б, то и бой Б против А не должен давать награду.
     *
     * @param userId     идентификатор игрока
     * @param opponentId идентификатор соперника
     * @param since      начало окна проверки
     * @return {@code true}, если награда за эту пару уже была
     */
    boolean hasRecentRewardedBattle(long userId, long opponentId, @NotNull Instant since);
}
