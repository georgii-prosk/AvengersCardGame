package com.avengers.cardgame.service.command;

/**
 * Тексты общих ответов на команды.
 */
public final class CommandMessages {

    /** Ответ на неизвестную команду. */
    public static final String UNKNOWN_COMMAND =
            "Неизвестная команда. Введите /help для списка команд.";

    /** Ответ при ошибке выполнения команды. */
    public static final String ERROR =
            "Произошла ошибка при обработке команды.";

    private CommandMessages() {
    }
}
