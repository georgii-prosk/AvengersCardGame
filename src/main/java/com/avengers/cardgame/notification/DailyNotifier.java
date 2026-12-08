package com.avengers.cardgame.notification;

/**
 * Уведомляет игрока о доступности ежедневной награды.
 */
public interface DailyNotifier {

    /**
     * Отправляет уведомление игроку.
     *
     * @param userId идентификатор игрока
     */
    void notifyDailyAvailable(long userId);
}
