package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: у администратора нет активного черновика промокода.
 */
public class PromoDraftNotFoundException extends AppException {

    /** Идентификатор администратора. */
    private final long adminId;

    /**
     * @param adminId идентификатор администратора
     */
    public PromoDraftNotFoundException(long adminId) {
        super("Promo draft not found: adminId=" + adminId);
        this.adminId = adminId;
    }

    /**
     * @return идентификатор администратора
     */
    public long adminId() {
        return adminId;
    }
}
