package com.avengers.cardgame.service;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Найденная команда вместе с аргументами запроса.
 *
 * @param command   найденный обработчик
 * @param arguments аргументы после имени команды
 */
public record ResolvedCommand(CommandHandler command, @NotNull List<String> arguments) {
}
