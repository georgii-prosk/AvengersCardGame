package com.avengers.cardgame.model;

import java.time.LocalDateTime;

/**
 * Фабрика профилей пользователей для тестов.
 * <p>
 * Содержит удобные перегрузки, которые не нужны production-коду.
 */
public final class TestUser {

    private TestUser() {
    }

    /**
     * Создаёт профиль без данных о /daily.
     *
     * @return профиль пользователя
     */
    public static User of(long userId, PlayerName playerName, Bio bio,
                          int balance, int shards, int cardCount,
                          LocalDateTime createdAt, LocalDateTime updatedAt) {
        return new User(userId, playerName, bio, balance, shards, cardCount,
                createdAt, updatedAt, null, null);
    }

    /**
     * Создаёт профиль без кусочков и данных о /daily.
     *
     * @return профиль пользователя
     */
    public static User of(long userId, PlayerName playerName, Bio bio,
                          int balance, int cardCount,
                          LocalDateTime createdAt, LocalDateTime updatedAt) {
        return of(userId, playerName, bio, balance, 0, cardCount, createdAt, updatedAt);
    }

    /**
     * Создаёт профиль без кусочков, но с данными о /daily.
     *
     * @return профиль пользователя
     */
    public static User of(long userId, PlayerName playerName, Bio bio,
                          int balance, int cardCount,
                          LocalDateTime createdAt, LocalDateTime updatedAt,
                          LocalDateTime lastDailyAt, LocalDateTime dailyNotifiedAt) {
        return new User(userId, playerName, bio, balance, 0, cardCount,
                createdAt, updatedAt, lastDailyAt, dailyNotifiedAt);
    }

    /**
     * Создаёт профиль со всеми данными.
     *
     * @return профиль пользователя
     */
    public static User of(long userId, PlayerName playerName, Bio bio,
                          int balance, int shards, int cardCount,
                          LocalDateTime createdAt, LocalDateTime updatedAt,
                          LocalDateTime lastDailyAt, LocalDateTime dailyNotifiedAt) {
        return new User(userId, playerName, bio, balance, shards, cardCount,
                createdAt, updatedAt, lastDailyAt, dailyNotifiedAt);
    }
}
