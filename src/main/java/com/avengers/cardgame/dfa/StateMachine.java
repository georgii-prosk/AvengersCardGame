package com.avengers.cardgame.dfa;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Детерминированный конечный автомат.
 * <p>
 * По текущему состоянию и событию выбирает ровно один переход и возвращает его результат.
 *
 * @param <S> тип состояния
 * @param <E> тип события
 * @param <D> тип данных сценария
 * @param <C> тип контекста выполнения
 * @param <O> тип эффекта
 */
public final class StateMachine<S, E, D, C, O> {

    private final Map<S, List<Transition<S, E, D, C, O>>> transitions;

    public StateMachine(Map<S, List<Transition<S, E, D, C, O>>> transitions) {
        this.transitions = Map.copyOf(transitions);
    }

    /**
     * Ищет и выполняет переход.
     *
     * @return результат перехода или пустой {@link Optional}, если перехода нет
     */
    public Optional<TransitionResult<S, D, O>> fire(S state, D data, E event, C context) {
        Objects.requireNonNull(state, "State must not be null");
        Objects.requireNonNull(event, "Event must not be null");

        return transitions.getOrDefault(state, List.of()).stream()
                .filter(transition -> transition.matches(event))
                .findFirst()
                .map(transition -> transition.handler().handle(state, data, event, context));
    }

    /**
     * Проверяет, есть ли переход из состояния по событию.
     */
    public boolean supports(S state, E event) {
        return transitions.getOrDefault(state, List.of()).stream()
                .anyMatch(transition -> transition.matches(event));
    }
}
