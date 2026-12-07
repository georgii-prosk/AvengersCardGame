package com.avengers.cardgame.command;

/**
 * Генератор токенов сессий.
 */
public interface TokenGenerator {

    /**
     * Создаёт новый токен.
     */
    String next();
}
