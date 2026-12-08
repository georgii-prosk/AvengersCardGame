package com.avengers.cardgame.dialog;

import java.time.Instant;
import java.util.Objects;

/**
 * Состояние диалога пользователя.
 *
 * @param userId    идентификатор пользователя
 * @param state     состояние корневого автомата
 * @param data      данные корневого автомата
 * @param updatedAt время последнего обновления
 */
public record DialogSession(
        long userId,
        DialogState state,
        DialogData data,
        Instant updatedAt
) {

    public DialogSession {
        Objects.requireNonNull(state, "State must not be null");
        Objects.requireNonNull(data, "Data must not be null");
        Objects.requireNonNull(updatedAt, "UpdatedAt must not be null");
    }
}
