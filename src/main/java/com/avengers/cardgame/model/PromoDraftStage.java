package com.avengers.cardgame.model;

/**
 * Шаг мастера создания промокода.
 */
public enum PromoDraftStage {
    /** Выбор лимита активаций. */
    LIMIT,
    /** Выбор срока действия. */
    EXPIRY,
    /** Добавление наград. */
    REWARDS,
    /** Подтверждение и создание промокода. */
    CONFIRMATION
}
