package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: соперник недоступен для боя.
 * <p>
 * Используется и для конкретного соперника с неполной колодой, и для
 * случая, когда подходящих соперников нет вообще.
 */
public class OpponentUnavailableException extends AppException {

    /**
     * Создаёт ошибку для случая, когда подходящих соперников нет.
     */
    public OpponentUnavailableException() {
        this(0);
    }

    /**
     * @param opponentId идентификатор недоступного соперника
     */
    public OpponentUnavailableException(long opponentId) {
        super(opponentId == 0
                ? "No opponents available"
                : "Opponent is unavailable: opponentId=" + opponentId);
    }
}
