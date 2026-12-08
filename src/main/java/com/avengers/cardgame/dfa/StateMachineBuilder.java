package com.avengers.cardgame.dfa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Построитель детерминированного автомата.
 * <p>
 * Один переход на пару «состояние + тип события». Попытка добавить второй
 * такой переход считается ошибкой конфигурации.
 *
 * @param <S> тип состояния
 * @param <E> тип события
 * @param <D> тип данных сценария
 * @param <C> тип контекста выполнения
 * @param <O> тип эффекта
 */
public final class StateMachineBuilder<S, E, D, C, O> {

    private final Map<S, List<Transition<S, E, D, C, O>>> transitions = new HashMap<>();
    private S currentState;

    /**
     * Начинает описание переходов из состояния.
     */
    public StateMachineBuilder<S, E, D, C, O> from(S state) {
        this.currentState = Objects.requireNonNull(state, "State must not be null");
        return this;
    }

    /**
     * Добавляет переход по событию из текущего состояния.
     */
    public <T extends E> StateMachineBuilder<S, E, D, C, O> on(
            Class<T> eventType,
            TransitionHandler<S, T, D, C, O> handler
    ) {
        if (currentState == null) {
            throw new IllegalStateException("Call from(state) before on(...)");
        }

        List<Transition<S, E, D, C, O>> list =
                transitions.computeIfAbsent(currentState, key -> new ArrayList<>());

        boolean duplicate = list.stream()
                .anyMatch(transition -> transition.eventType().equals(eventType));
        if (duplicate) {
            throw new IllegalStateException(
                    "Duplicate transition from " + currentState + " for " + eventType.getSimpleName());
        }

        TransitionHandler<S, E, D, C, O> adapted =
                (state, data, event, context) -> handler.handle(
                        state, data, eventType.cast(event), context);
        list.add(new Transition<>(eventType, adapted));
        return this;
    }

    /**
     * Создаёт автомат с заданными переходами.
     */
    public StateMachine<S, E, D, C, O> build() {
        Map<S, List<Transition<S, E, D, C, O>>> copy = new HashMap<>();
        transitions.forEach((state, list) -> copy.put(state, List.copyOf(list)));
        return new StateMachine<>(copy);
    }
}
