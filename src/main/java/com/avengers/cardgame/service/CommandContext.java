package com.avengers.cardgame.service;

import com.avengers.cardgame.bot.Bot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Контекст выполнения команды.
 * <p>
 * Содержит всё, что нужно команде: кто вызвал, куда отвечать,
 * аргументы и бота для отправки ответов.
 *
 * @param userId    идентификатор пользователя
 * @param chatId    идентификатор чата
 * @param userName  имя пользователя, может быть {@code null}
 * @param arguments аргументы команды
 * @param bot       бот для отправки ответов
 */
public record CommandContext(
        long userId,
        long chatId,
        @Nullable String userName,
        @NotNull List<String> arguments,
        @NotNull Bot bot
) {

    /**
     * Создаёт контекст с защитной копией аргументов.
     *
     * @param userId    идентификатор пользователя
     * @param chatId    идентификатор чата
     * @param userName  имя пользователя, может быть {@code null}
     * @param arguments аргументы команды
     * @param bot       бот для отправки ответов
     */
    public CommandContext {
        arguments = List.copyOf(arguments);
    }
}
