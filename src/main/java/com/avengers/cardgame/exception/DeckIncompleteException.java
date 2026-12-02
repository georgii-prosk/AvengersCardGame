package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: для боя нужна полная колода из трёх карточек.
 */
public class DeckIncompleteException extends AppException {

    /** Идентификатор игрока. */
    private final long userId;

    /**
     * @param userId идентификатор игрока
     */
    public DeckIncompleteException(long userId) {
        super("Deck is incomplete: userId=" + userId);
        this.userId = userId;
    }

    /**
     * @return идентификатор игрока
     */
    public long userId() {
        return userId;
    }
}
