package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.exception.BattleInProgressException;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Не даёт одному игроку запустить два боя одновременно.
 */
public class BattleGuard {

    private final Set<Long> battlesInProgress = ConcurrentHashMap.newKeySet();

    /**
     * Начинает бой игрока.
     *
     * @param userId идентификатор игрока
     * @throws BattleInProgressException если бой этого игрока уже обрабатывается
     */
    public void begin(long userId) throws BattleInProgressException {
        if (!battlesInProgress.add(userId)) {
            throw new BattleInProgressException(userId);
        }
    }

    /**
     * Завершает бой игрока.
     *
     * @param userId идентификатор игрока
     */
    public void end(long userId) {
        battlesInProgress.remove(userId);
    }
}
