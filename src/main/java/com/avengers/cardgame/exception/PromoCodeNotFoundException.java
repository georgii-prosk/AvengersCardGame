package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: промокод с указанным кодом не найден.
 */
public class PromoCodeNotFoundException extends AppException {

    /** Код промокода. */
    private final String code;

    /**
     * @param code код промокода
     */
    public PromoCodeNotFoundException(String code) {
        super("Promo code not found: " + code);
        this.code = code;
    }

    /**
     * @return код промокода
     */
    public String code() {
        return code;
    }
}
