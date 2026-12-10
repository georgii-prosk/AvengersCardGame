package com.avengers.cardgame.dfa;

import java.util.Objects;

/**
 * Детерминированный переход: из конкретного состояния по событию заданного типа.
 *
 * @param eventType тип события
 * @param handler   обработчик перехода
 * @param <S>       тип состояния
 * @param <E>       тип события
 * @param <D>       тип данных сценария
 * @param <C>       тип контекста выполнения
 * @param <O>       тип эффекта
 */
public record Transition<S, E, D, C, O>(
        Class<? extends E> eventType,
        TransitionHandler<S, E, D, C, O> handler
) {

    public Transition {
        Objects.requireNonNull(eventType, "Event type must not be null");
        Objects.requireNonNull(handler, "Transition handler must not be null");
    }

    public boolean matches(E event) {
        return eventType.isInstance(event);
    }
}
