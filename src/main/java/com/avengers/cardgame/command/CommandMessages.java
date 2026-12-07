package com.avengers.cardgame.command;

/**
 * Общие тексты диалогового слоя.
 */
public final class CommandMessages {

    public String unknownCommand() {
        return "Неизвестная команда. Введите /help для списка команд.";
    }

    public String error() {
        return "Произошла ошибка при обработке команды.";
    }

    public String sessionExpired() {
        return "Сессия истекла. Начните действие заново.";
    }

    public String actionUnavailable() {
        return "Это действие сейчас недоступно.";
    }

    public String cancelled() {
        return "Действие отменено.";
    }
}
