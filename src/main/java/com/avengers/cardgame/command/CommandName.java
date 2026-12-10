package com.avengers.cardgame.command;

import java.util.Objects;

/**
 * Имя команды.
 *
 * @param value текст команды, например {@code /setname}
 */
public record CommandName(String value) {

    public CommandName {
        Objects.requireNonNull(value, "Command name must not be null");
        if (!value.startsWith("/") || value.contains(" ")) {
            throw new IllegalArgumentException("Invalid command name: " + value);
        }
    }
}
