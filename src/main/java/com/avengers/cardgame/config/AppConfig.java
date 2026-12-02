package com.avengers.cardgame.config;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Set;

/**
 * Корневая конфигурация приложения.
 *
 * @param botToken токен Telegram-бота
 * @param database параметры подключения к базе данных
 * @param game     игровые настройки (кулдауны, интервалы планировщика)
 * @param adminIds идентификаторы администраторов; пустое множество отключает админ-команды
 */
public record AppConfig(
        String botToken,
        DatabaseConfig database,
        GameConfig game,
        @NotNull Set<Long> adminIds
) {

    /**
     * Создаёт конфигурацию с проверкой инвариантов.
     *
     * @throws NullPointerException если {@code adminIds} равен {@code null}
     */
    public AppConfig {
        Objects.requireNonNull(adminIds, "Admin ids must not be null");
        adminIds = Set.copyOf(adminIds);
    }

    /**
     * Создаёт конфигурацию без администраторов.
     * <p>
     * Перегрузка сохраняет совместимость с кодом, который ещё не знает
     * о списке администраторов.
     *
     * @param botToken токен Telegram-бота
     * @param database параметры подключения к базе данных
     * @param game     игровые настройки
     */
    public AppConfig(String botToken, DatabaseConfig database, GameConfig game) {
        this(botToken, database, game, Set.of());
    }
}
