package com.avengers.cardgame.dfa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты чистого ДКА.
 */
class StateMachineTest {

    private enum State {
        A,
        B
    }

    private interface Event {
        record Go() implements Event {
        }

        record Stop() implements Event {
        }

        record Unknown() implements Event {
        }
    }

    private StateMachine<State, Event, String, Void, String> machine() {
        return new StateMachineBuilder<State, Event, String, Void, String>()
                .from(State.A)
                    .on(Event.Go.class, (state, data, event, context) ->
                            new TransitionResult<>(
                                    Optional.of(State.B), data + ">go", List.of("go")))
                    .on(Event.Stop.class, (state, data, event, context) ->
                            new TransitionResult<>(
                                    Optional.empty(), data + ">stop", List.of("stop")))
                .from(State.B)
                    .on(Event.Stop.class, (state, data, event, context) ->
                            new TransitionResult<>(
                                    Optional.empty(), data + ">stop-b", List.of("stop-b")))
                .build();
    }

    @Test
    @DisplayName("Переход меняет состояние и возвращает эффекты")
    void movesToNextState() {
        TransitionResult<State, String, String> result = machine()
                .fire(State.A, "start", new Event.Go(), null)
                .orElseThrow();

        assertEquals(Optional.of(State.B), result.nextState());
        assertEquals("start>go", result.data());
        assertEquals(List.of("go"), result.effects());
    }

    @Test
    @DisplayName("Пустое следующее состояние означает завершение сценария")
    void finishesWithoutFinalState() {
        TransitionResult<State, String, String> result = machine()
                .fire(State.A, "start", new Event.Stop(), null)
                .orElseThrow();

        assertTrue(result.nextState().isEmpty());
        assertEquals("start>stop", result.data());
    }

    @Test
    @DisplayName("Отсутствующий переход возвращает пустой Optional")
    void returnsEmptyForUnknownEvent() {
        assertTrue(machine().fire(State.B, "data", new Event.Go(), null).isEmpty());
    }

    @Test
    @DisplayName("Дублирующийся переход запрещён")
    void rejectsDuplicateTransition() {
        StateMachineBuilder<State, Event, String, Void, String> builder =
                new StateMachineBuilder<State, Event, String, Void, String>()
                        .from(State.A)
                        .on(Event.Go.class, (state, data, event, context) ->
                                new TransitionResult<>(
                                        Optional.empty(), data, List.of()));

        assertThrows(IllegalStateException.class, () -> builder
                .on(Event.Go.class, (state, data, event, context) ->
                        new TransitionResult<>(Optional.empty(), data, List.of())));
    }
}
