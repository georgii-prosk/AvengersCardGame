package com.avengers.cardgame.dialog;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Хранилище диалоговых сессий.
 */
public interface DialogSessionStore {

    /**
     * Возвращает сессию пользователя.
     */
    Optional<DialogSession> findByUser(long userId);

    /**
     * Сохраняет или заменяет сессию.
     */
    void save(DialogSession session);

    /**
     * Удаляет сессию пользователя.
     */
    void remove(long userId);

    /**
     * Удаляет сессии, истёкшие относительно указанного момента.
     */
    void removeExpired(Instant now, Duration ttl);
}
