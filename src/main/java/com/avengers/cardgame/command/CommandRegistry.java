package com.avengers.cardgame.command;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Реестр команд: находит команду по имени из текста сообщения.
 */
public final class CommandRegistry {

    private final Map<String, Command> commands;

    public CommandRegistry(List<Command> commands) {
        Map<String, Command> map = new HashMap<>();
        for (Command command : commands) {
            String key = command.name().value().toLowerCase(Locale.ROOT);
            if (map.putIfAbsent(key, command) != null) {
                throw new IllegalArgumentException("Duplicate command: " + command.name().value());
            }
        }
        this.commands = Map.copyOf(map);
    }

    /**
     * Находит команду по первому слову сообщения.
     */
    public Optional<Command> find(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String trimmed = text.trim();
        int space = trimmed.indexOf(' ');
        String token = space < 0 ? trimmed : trimmed.substring(0, space);
        return Optional.ofNullable(commands.get(token.toLowerCase(Locale.ROOT)));
    }
}
