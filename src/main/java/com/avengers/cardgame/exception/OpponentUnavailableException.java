package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: соперник недоступен для боя.
 * <p>
 * Используется и для конкретного соперника с неполной колодой, и для
 * случая, когда подходящих соперников нет вообще.
 */
public class OpponentUnavailableException extends AppException {

    /** Идентификатор соперника; {@code 0} — соперников нет. */
    private final long opponentId;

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
        this.opponentId = opponentId;
    }

    /**
     * @return идентификатор недоступного соперника или {@code 0}, если соперников нет
     */
    public long opponentId() {
        return opponentId;
    }
}
