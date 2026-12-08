package com.avengers.cardgame.command;

import org.jetbrains.annotations.Nullable;

/**
 * Контекст выполнения команды/перехода.
 *
 * @param userId   идентификатор пользователя
 * @param chatId   идентификатор чата
 * @param userName имя пользователя, может быть {@code null}
 */
public record CommandContext(
        long userId,
        long chatId,
        @Nullable String userName
) {
}
