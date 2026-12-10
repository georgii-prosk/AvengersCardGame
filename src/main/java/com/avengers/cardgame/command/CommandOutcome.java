package com.avengers.cardgame.command;

import com.avengers.cardgame.messaging.Outgoing;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Результат обработки шага сценария.
 *
 * @param next    следующий активный сценарий; пустой — сценарий завершён
 * @param effects сообщения для отправки
 */
public record CommandOutcome(
        Optional<ActiveCommand> next,
        List<Outgoing> effects
) {

    public CommandOutcome {
        Objects.requireNonNull(next, "Next command must not be null");
        Objects.requireNonNull(effects, "Effects must not be null");
        effects = List.copyOf(effects);
    }
}
