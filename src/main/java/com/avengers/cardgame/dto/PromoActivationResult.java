package com.avengers.cardgame.dto;

import com.avengers.cardgame.model.PromoReward;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Результат успешной активации промокода.
 *
 * @param code            код промокода в верхнем регистре
 * @param grantedRewards  фактически выданные награды
 * @param balance         баланс валюты после активации
 * @param shards          баланс кусочков после активации
 */
public record PromoActivationResult(
        @NotNull String code,
        @NotNull List<PromoReward> grantedRewards,
        int balance,
        int shards
) {

    /**
     * Создаёт результат с проверкой инвариантов.
     *
     * @throws NullPointerException     если код или список наград равны {@code null}
     * @throws IllegalArgumentException если код пустой, список наград пуст
     *                                  или балансы отрицательные
     */
    public PromoActivationResult {
        Objects.requireNonNull(code, "Promo code must not be null");
        if (code.isBlank()) {
            throw new IllegalArgumentException("Promo code must not be blank");
        }
        Objects.requireNonNull(grantedRewards, "Granted rewards must not be null");
        if (grantedRewards.isEmpty()) {
            throw new IllegalArgumentException("Granted rewards must not be empty");
        }
        if (balance < 0) {
            throw new IllegalArgumentException("Balance must be non-negative");
        }
        if (shards < 0) {
            throw new IllegalArgumentException("Shards must be non-negative");
        }
        grantedRewards = List.copyOf(grantedRewards);
    }
}
