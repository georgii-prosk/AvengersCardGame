package com.avengers.cardgame.dfa;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Результат срабатывания перехода.
 *
 * @param nextState следующее состояние; {@link Optional#empty()} означает завершение сценария
 * @param data      обновлённые данные сценария
 * @param effects   эффекты, которые должен выполнить внешний слой
 * @param <S>       тип состояния
 * @param <D>       тип данных сценария
 * @param <O>       тип эффекта
 */
public record TransitionResult<S, D, O>(
        Optional<S> nextState,
        D data,
        List<O> effects
) {

    public TransitionResult {
        Objects.requireNonNull(nextState, "Next state must not be null");
        Objects.requireNonNull(effects, "Effects must not be null");
        effects = List.copyOf(effects);
    }
}
