package com.avengers.cardgame.command;

import com.avengers.cardgame.exception.AppException;

import java.util.List;

/**
 * Команда бота. Может быть одношаговой или запускать сценарий с состояниями.
 */
public interface Command {

    /**
     * Возвращает имя команды.
     */
    CommandName name();

    /**
     * Возвращает описание команды для справки.
     */
    String description();

    /**
     * Запускает команду.
     *
     * @param ctx  контекст выполнения
     * @param args аргументы, переданные вместе с командой
     * @return активный сценарий (если нужен) и сообщения для отправки
     */
    CommandStart start(CommandContext ctx, List<String> args) throws AppException;
}
