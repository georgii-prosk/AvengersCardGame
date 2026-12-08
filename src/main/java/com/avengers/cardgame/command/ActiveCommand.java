package com.avengers.cardgame.command;

import com.avengers.cardgame.exception.AppException;

import java.util.List;
import java.util.Optional;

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

    /**
     * Тихо завершает сценарий при переходе к другой команде.
     * <p>
     * По умолчанию не отправляет сообщение об отмене.
     *
     * @param ctx контекст выполнения
     * @return результат завершения сценария
     */
    default CommandOutcome switchAway(CommandContext ctx) {
        return new CommandOutcome(Optional.empty(), List.of());
    }
}
