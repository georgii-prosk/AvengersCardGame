package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: промокод с таким кодом уже существует.
 */
public class PromoCodeAlreadyExistsException extends AppException {

    /** Код промокода. */
    private final String code;

    /**
     * @param code код промокода
     */
    public PromoCodeAlreadyExistsException(String code) {
        super("Promo code already exists: " + code);
        this.code = code;
    }

    /**
     * @return код промокода
     */
    public String code() {
        return code;
    }
}
