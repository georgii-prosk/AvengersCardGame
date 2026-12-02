package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Колода игрока из трёх слотов.
 * <p>
 * Колода может быть неполной: пустой слот представлен
 * {@link Optional#empty()}. Порядок слотов важен и совпадает
 * с порядком раундов боя.
 *
 * @param userId идентификатор владельца колоды
 * @param slots  идентификаторы героев по слотам 1–3
 */
public record Deck(long userId, @NotNull List<Optional<Long>> slots) {

    /** Количество слотов в колоде. */
    public static final int SLOT_COUNT = 3;

    /**
     * Создаёт колоду с проверкой инвариантов.
     *
     * @throws NullPointerException     если список слотов равен {@code null}
     *                                  или содержит {@code null}
     * @throws IllegalArgumentException если количество слотов не равно {@value #SLOT_COUNT}
     */
    public Deck {
        Objects.requireNonNull(slots, "Deck slots must not be null");
        if (slots.size() != SLOT_COUNT) {
            throw new IllegalArgumentException("Deck must contain exactly " + SLOT_COUNT + " slots");
        }
        slots = List.copyOf(slots);
    }

    /**
     * Создаёт пустую колоду игрока.
     *
     * @param userId идентификатор владельца
     * @return пустая колода
     */
    public static @NotNull Deck empty(long userId) {
        return new Deck(userId, List.of(Optional.empty(), Optional.empty(), Optional.empty()));
    }

    /**
     * Возвращает героя в указанном слоте.
     *
     * @param slot номер слота от 1 до {@value #SLOT_COUNT}
     * @return идентификатор героя или пустой {@link Optional}, если слот пуст
     * @throws IllegalArgumentException если номер слота вне диапазона
     */
    public @NotNull Optional<Long> heroIdAt(int slot) {
        requireValidSlot(slot);
        return slots.get(slot - 1);
    }

    /**
     * Проверяет, заполнены ли все слоты колоды.
     *
     * @return {@code true}, если в колоде есть все три героя
     */
    public boolean isComplete() {
        return slots.stream().allMatch(Optional::isPresent);
    }

    /**
     * Возвращает количество заполненных слотов.
     *
     * @return число заполненных слотов от 0 до {@value #SLOT_COUNT}
     */
    public int filledSlots() {
        return (int) slots.stream().filter(Optional::isPresent).count();
    }

    /**
     * Проверяет корректность номера слота.
     *
     * @param slot номер слота
     * @throws IllegalArgumentException если номер слота вне диапазона
     */
    private static void requireValidSlot(int slot) {
        if (slot < 1 || slot > SLOT_COUNT) {
            throw new IllegalArgumentException("Deck slot must be between 1 and " + SLOT_COUNT);
        }
    }
}
