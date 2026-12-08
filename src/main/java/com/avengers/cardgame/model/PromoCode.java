package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Промокод.
 *
 * @param id              идентификатор промокода
 * @param code            код в верхнем регистре
 * @param activationLimit максимальное число активаций; {@code 0} — без ограничения
 * @param expiresOn       дата окончания действия; {@code null} — бессрочно
 * @param active          признак включённого промокода
 * @param rewards         награды промокода
 * @param activationCount текущее число активаций
 */
public record PromoCode(
        long id,
        @NotNull String code,
        int activationLimit,
        @Nullable LocalDate expiresOn,
        boolean active,
        @NotNull List<PromoReward> rewards,
        int activationCount
) {

    /**
     * Создаёт промокод с проверкой инвариантов.
     *
     * @throws NullPointerException     если код или список наград равны {@code null}
     * @throws IllegalArgumentException если код пустой, лимит или число активаций
     *                                  отрицательные, либо список наград пуст
     */
    public PromoCode {
        Objects.requireNonNull(code, "Promo code must not be null");
        if (code.isBlank()) {
            throw new IllegalArgumentException("Promo code must not be blank");
        }
        if (activationLimit < 0) {
            throw new IllegalArgumentException("Activation limit must be non-negative");
        }
        if (activationCount < 0) {
            throw new IllegalArgumentException("Activation count must be non-negative");
        }
        Objects.requireNonNull(rewards, "Promo rewards must not be null");
        if (rewards.isEmpty()) {
            throw new IllegalArgumentException("Promo code must contain at least one reward");
        }
        rewards = List.copyOf(rewards);
    }

    /**
     * Проверяет, что число активаций не ограничено.
     *
     * @return {@code true}, если лимит равен нулю
     */
    public boolean hasUnlimitedActivations() {
        return activationLimit == 0;
    }
}
