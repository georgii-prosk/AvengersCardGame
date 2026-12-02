package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: бой этого игрока уже обрабатывается.
 */
public class BattleInProgressException extends AppException {

    /** Идентификатор игрока. */
    private final long userId;

    /**
     * @param userId идентификатор игрока
     */
    public BattleInProgressException(long userId) {
        super("Battle is already being processed: userId=" + userId);
        this.userId = userId;
    }

    /**
     * @return идентификатор игрока
     */
    public long userId() {
        return userId;
    }
}
