package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: номер слота колоды вне диапазона 1–3.
 */
public class InvalidDeckSlotException extends AppException {

    /** Некорректный номер слота. */
    private final int slot;

    /**
     * @param slot некорректный номер слота
     */
    public InvalidDeckSlotException(int slot) {
        super("Invalid deck slot: " + slot);
        this.slot = slot;
    }

    /**
     * @return некорректный номер слота
     */
    public int slot() {
        return slot;
    }
}
