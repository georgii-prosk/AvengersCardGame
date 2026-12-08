package com.avengers.cardgame.command;

import java.util.List;
import java.util.Objects;

/**
 * Разобранные callback-данные.
 *
 * @param token  токен сессии
 * @param action код действия
 * @param args   аргументы действия
 */
public record CallbackData(
        String token,
        String action,
        List<String> args
) {

    public CallbackData {
        Objects.requireNonNull(token, "Token must not be null");
        Objects.requireNonNull(action, "Action must not be null");
        Objects.requireNonNull(args, "Arguments must not be null");
        args = List.copyOf(args);
    }
}
