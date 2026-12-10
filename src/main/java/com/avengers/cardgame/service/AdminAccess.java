package com.avengers.cardgame.service;

/**
 * Проверка прав администратора.
 */
public interface AdminAccess {

    /**
     * Проверяет, является ли пользователь администратором.
     *
     * @param userId идентификатор пользователя
     * @return {@code true}, если пользователь входит в список администраторов
     */
    boolean isAdmin(long userId);
}
