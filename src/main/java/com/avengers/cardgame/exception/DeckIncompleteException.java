package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: для боя нужна полная колода из трёх карточек.
 */
public class DeckIncompleteException extends AppException {

    /**
     * @param userId идентификатор игрока
     */
    public DeckIncompleteException(long userId) {
        super("Deck is incomplete: userId=" + userId);
    }
}
