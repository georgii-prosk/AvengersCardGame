package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Непустой неизменяемый список.
 *
 * @param values элементы списка
 * @param <T>    тип элемента
 */
public record NonEmptyList<T>(@NotNull List<T> values) {

    /**
     * Создаёт непустой список с защитной копией элементов.
     *
     * @throws NullPointerException     если список равен {@code null}
     * @throws IllegalArgumentException если список пуст
     */
    public NonEmptyList {
        Objects.requireNonNull(values, "Values must not be null");
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Values must not be empty");
        }
        values = List.copyOf(values);
    }

    /**
     * Создаёт список из одного элемента.
     *
     * @param value элемент
     * @return непустой список
     * @param <T> тип элемента
     */
    public static <T> @NotNull NonEmptyList<T> of(@NotNull T value) {
        return new NonEmptyList<>(List.of(value));
    }

    /**
     * Возвращает новый список с добавленным в конец элементом.
     *
     * @param value добавляемый элемент
     * @return новый непустой список
     */
    public @NotNull NonEmptyList<T> add(@NotNull T value) {
        Objects.requireNonNull(value, "Value must not be null");
        List<T> updated = new ArrayList<>(values);
        updated.add(value);
        return new NonEmptyList<>(updated);
    }

    /**
     * Возвращает элементы списка.
     *
     * @return неизменяемый список элементов
     */
    public @NotNull List<T> toList() {
        return values;
    }
}
