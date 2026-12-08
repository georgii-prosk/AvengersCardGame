package com.avengers.cardgame.dfa;

/**
 * Выполняет переход и возвращает следующее состояние, данные и эффекты.
 *
 * @param <S> тип состояния
 * @param <E> тип события
 * @param <D> тип данных сценария
 * @param <C> тип контекста выполнения
 * @param <O> тип эффекта
 */
@FunctionalInterface
public interface TransitionHandler<S, E, D, C, O> {

    TransitionResult<S, D, O> handle(S state, D data, E event, C context);
}
