package com.avengers.cardgame.messaging;

/**
 * Фабрика callback-данных для inline-кнопок.
 * <p>
 * Позволяет рендерерам не зависеть от команд и формата callback-ов.
 */
public interface CallbackFactory {

    /**
     * Формирует callback-данные.
     *
     * @param action код действия
     * @param args   аргументы действия
     * @return строка callback-данных
     */
    String callback(String action, String... args);
}
