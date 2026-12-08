package com.avengers.cardgame.model;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Тесты для {@link NonEmptyList}.
 */
class NonEmptyListTest {

    @Test
    @DisplayName("Не допускает пустой список")
    void rejectsEmptyList() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new NonEmptyList<Integer>(List.of()));
    }

    @Test
    @DisplayName("Создаёт список из одного элемента")
    void createsSingleElementList() {
        NonEmptyList<Integer> list = NonEmptyList.of(1);

        Assertions.assertEquals(List.of(1), list.toList());
    }

    @Test
    @DisplayName("Добавляет элемент в конец")
    void addsElementToEnd() {
        NonEmptyList<Integer> list = NonEmptyList.of(1).add(2).add(3);

        Assertions.assertEquals(List.of(1, 2, 3), list.toList());
    }

    @Test
    @DisplayName("Возвращает неизменяемый список")
    void returnsImmutableList() {
        List<Integer> values = NonEmptyList.of(1).toList();

        Assertions.assertThrows(UnsupportedOperationException.class, () -> values.add(2));
    }
}
