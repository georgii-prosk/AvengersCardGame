package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Черновик промокода, который администратор собирает в пошаговом мастере.
 * <p>
 * Черновик хранится в памяти и не сохраняется в базе данных.
 *
 * @param adminId         идентификатор администратора
 * @param code            код промокода в верхнем регистре
 * @param activationLimit максимальное число активаций; {@code 0} — без ограничения
 * @param expiresOn       дата окончания действия; {@code null} — бессрочно
 * @param rewards         уже добавленные награды
 * @param stage           текущий шаг мастера
 */
public record PromoDraft(
        long adminId,
        @NotNull String code,
        int activationLimit,
        @Nullable LocalDate expiresOn,
        @NotNull List<PromoReward> rewards,
        @NotNull PromoDraftStage stage
) {

    /**
     * Создаёт черновик с проверкой инвариантов.
     *
     * @throws NullPointerException     если код, список наград или шаг равны {@code null}
     * @throws IllegalArgumentException если код пустой или лимит отрицательный
     */
    public PromoDraft {
        Objects.requireNonNull(code, "Promo code must not be null");
        if (code.isBlank()) {
            throw new IllegalArgumentException("Promo code must not be blank");
        }
        if (activationLimit < 0) {
            throw new IllegalArgumentException("Activation limit must be non-negative");
        }
        Objects.requireNonNull(rewards, "Promo rewards must not be null");
        rewards = List.copyOf(rewards);
        Objects.requireNonNull(stage, "Promo draft stage must not be null");
    }
}
