package com.avengers.cardgame.exception;

/**
 * Доменная ошибка: номер слота колоды вне диапазона 1–3.
 */
public class InvalidDeckSlotException extends AppException {

    /**
     * @param slot некорректный номер слота
     */
    public InvalidDeckSlotException(int slot) {
        super("Invalid deck slot: " + slot);
    }
}
