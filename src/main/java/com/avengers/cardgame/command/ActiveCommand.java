package com.avengers.cardgame.command;

import com.avengers.cardgame.exception.AppException;

import java.time.Instant;

/**
 * Активный сценарий команды.
 */
public interface ActiveCommand {

    String token();

    long userId();

    String name();

    Instant updatedAt();

    /**
     * Обрабатывает очередной ввод.
     */
    CommandOutcome handle(CommandContext ctx, UserInput input) throws AppException;

    /**
     * Отменяет сценарий и выполняет очистку.
     */
    CommandOutcome cancel(CommandContext ctx);
}
