package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: промокод недоступен для активации.
 */
public class PromoCodeUnavailableException extends AppException {

    /** Причина недоступности промокода. */
    public enum Reason {
        /** Промокод отключён администратором. */
        INACTIVE,
        /** Срок действия промокода истёк. */
        EXPIRED,
        /** Исчерпан лимит активаций. */
        EXHAUSTED
    }

    /** Код промокода. */
    private final String code;

    /** Причина недоступности. */
    private final Reason reason;

    /**
     * @param code   код промокода
     * @param reason причина недоступности
     */
    public PromoCodeUnavailableException(String code, Reason reason) {
        super("Promo code is unavailable: code=" + code + ", reason=" + reason);
        this.code = code;
        this.reason = reason;
    }

    /**
     * @return код промокода
     */
    public String code() {
        return code;
    }

    /**
     * @return причина недоступности
     */
    public Reason reason() {
        return reason;
    }
}
