package com.avengers.cardgame.command;

import com.avengers.cardgame.exception.AppException;

/**
 * Активный сценарий команды.
 */
public interface ActiveCommand {

    String token();

    String name();

    /**
     * Обрабатывает очередной ввод.
     */
    CommandOutcome handle(CommandContext ctx, UserInput input) throws AppException;

    /**
     * Отменяет сценарий и выполняет очистку.
     */
    CommandOutcome cancel(CommandContext ctx);
}
