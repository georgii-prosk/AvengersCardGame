package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: некорректные данные промокода или его награды.
 */
public class InvalidPromoException extends AppException {

    /**
     * @param message описание ошибки
     */
    public InvalidPromoException(String message) {
        super(message);
    }

    /**
     * @param message описание ошибки
     * @param cause   причина
     */
    public InvalidPromoException(String message, Throwable cause) {
        super(message, cause);
    }
}
