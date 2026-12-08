package com.avengers.cardgame.command;

import com.avengers.cardgame.messaging.Outgoing;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Результат запуска команды.
 *
 * @param activeCommand активный сценарий, если команда ждёт данные
 * @param effects       сообщения для отправки
 */
public record CommandStart(
        Optional<ActiveCommand> activeCommand,
        List<Outgoing> effects
) {

    public CommandStart {
        Objects.requireNonNull(activeCommand, "Active command must not be null");
        Objects.requireNonNull(effects, "Effects must not be null");
        effects = List.copyOf(effects);
    }
}
