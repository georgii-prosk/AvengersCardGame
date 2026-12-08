package com.avengers.cardgame.command;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Общие тексты диалогового слоя.
 *
 * @param unknownCommand     сообщение о неизвестной команде
 * @param error              сообщение об ошибке обработки
 * @param sessionExpired     сообщение об истёкшей сессии
 * @param actionUnavailable  сообщение о недоступном действии
 * @param cancelled          сообщение об отмене действия
 */
public record CommandMessages(
        @NotNull String unknownCommand,
        @NotNull String error,
        @NotNull String sessionExpired,
        @NotNull String actionUnavailable,
        @NotNull String cancelled
) {

    /**
     * Создаёт стандартные тексты.
     */
    public CommandMessages() {
        this(
                "Неизвестная команда. Введите /help для списка команд.",
                "Произошла ошибка при обработке команды.",
                "Сессия истекла. Начните действие заново.",
                "Это действие сейчас недоступно.",
                "Действие отменено."
        );
    }

    /**
     * Проверяет, что все тексты заданы.
     *
     * @throws NullPointerException если какой-либо текст равен {@code null}
     */
    public CommandMessages {
        Objects.requireNonNull(unknownCommand, "Unknown command message must not be null");
        Objects.requireNonNull(error, "Error message must not be null");
        Objects.requireNonNull(sessionExpired, "Session expired message must not be null");
        Objects.requireNonNull(actionUnavailable, "Action unavailable message must not be null");
        Objects.requireNonNull(cancelled, "Cancelled message must not be null");
    }
}
