package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: бой этого игрока уже обрабатывается.
 */
public class BattleInProgressException extends AppException {

    /**
     * @param userId идентификатор игрока
     */
    public BattleInProgressException(long userId) {
        super("Battle is already being processed: userId=" + userId);
    }
}
