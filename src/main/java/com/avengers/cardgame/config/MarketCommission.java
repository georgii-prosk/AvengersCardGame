package com.avengers.cardgame.config;

/**
 * Комиссия рынка в процентах.
 *
 * @param percent размер комиссии от 0 до 100
 */
public record MarketCommission(int percent) {

    /**
     * Проверяет корректность размера комиссии.
     *
     * @throws IllegalArgumentException если комиссия вне диапазона 0..100
     */
    public MarketCommission {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("Market commission percent must be between 0 and 100");
        }
    }
}
