package com.avengers.cardgame.config;

import org.jetbrains.annotations.NotNull;

/**
 * Настройки промокодов.
 *
 * @param maxRewards максимальное количество наград в одном промокоде
 */
public record PromoConfig(int maxRewards) {

    /**
     * Создаёт конфигурацию промокодов с проверкой инвариантов.
     *
     * @throws IllegalArgumentException если максимальное количество наград не положительное
     */
    public PromoConfig {
        if (maxRewards <= 0) {
            throw new IllegalArgumentException("Maximum promo rewards must be positive");
        }
    }

    /**
     * Возвращает конфигурацию промокодов по умолчанию.
     *
     * @return конфигурация с максимумом 10 наград
     */
    public static @NotNull PromoConfig defaults() {
        return new PromoConfig(10);
    }
}
