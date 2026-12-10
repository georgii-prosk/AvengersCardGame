package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: игрок уже активировал этот промокод.
 */
public class PromoAlreadyActivatedException extends AppException {

    /** Идентификатор игрока. */
    private final long userId;

    /** Код промокода. */
    private final String code;

    /**
     * @param userId идентификатор игрока
     * @param code   код промокода
     */
    public PromoAlreadyActivatedException(long userId, String code) {
        super("Promo code already activated: userId=" + userId + ", code=" + code);
        this.userId = userId;
        this.code = code;
    }

    /**
     * @return идентификатор игрока
     */
    public long userId() {
        return userId;
    }

    /**
     * @return код промокода
     */
    public String code() {
        return code;
    }
}
