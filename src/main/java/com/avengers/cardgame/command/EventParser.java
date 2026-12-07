package com.avengers.cardgame.command;

import java.util.Optional;

/**
 * Преобразует ввод пользователя в типизированное событие сценария.
 *
 * @param <S> тип состояния
 * @param <E> тип события
 * @param <D> тип данных сценария
 */
@FunctionalInterface
public interface EventParser<S, E, D> {

    Optional<E> parse(S state, D data, UserInput input);
}
