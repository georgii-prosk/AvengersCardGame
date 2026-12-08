package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Черновик промокода в виде пошагового type-state.
 * <p>
 * Каждый шаг представлен отдельным типом, поэтому недопустимый переход
 * не компилируется. Черновик хранится в памяти и не сохраняется в базе.
 */
public sealed interface PromoDraft permits PromoDraft.NameSelection,
        PromoDraft.LimitSelection, PromoDraft.ExpirationSelection,
        PromoDraft.RewardsSelection, PromoDraft.Confirmation {

    /**
     * Возвращает идентификатор администратора.
     *
     * @return идентификатор администратора
     */
    long adminId();

    /**
     * Шаг выбора кода промокода.
     *
     * @param adminId идентификатор администратора
     * @param code    код промокода
     */
    record NameSelection(long adminId, @NotNull String code) implements PromoDraft {

        /**
         * Создаёт шаг выбора кода.
         *
         * @throws NullPointerException     если код равен {@code null}
         * @throws IllegalArgumentException если код пустой
         */
        public NameSelection {
            Objects.requireNonNull(code, "Promo code must not be null");
            if (code.isBlank()) {
                throw new IllegalArgumentException("Promo code must not be blank");
            }
        }

        /**
         * Задаёт лимит активаций и переходит к шагу срока.
         *
         * @param activationLimit лимит активаций; {@code 0} — без ограничения
         * @return следующий шаг
         */
        public @NotNull LimitSelection limit(int activationLimit) {
            return new LimitSelection(adminId, code, activationLimit);
        }
    }

    /**
     * Шаг выбора лимита активаций.
     *
     * @param adminId         идентификатор администратора
     * @param code            код промокода
     * @param activationLimit лимит активаций
     */
    record LimitSelection(long adminId, @NotNull String code, int activationLimit)
            implements PromoDraft {

        /**
         * Создаёт шаг выбора лимита.
         *
         * @throws NullPointerException     если код равен {@code null}
         * @throws IllegalArgumentException если код пустой или лимит отрицательный
         */
        public LimitSelection {
            Objects.requireNonNull(code, "Promo code must not be null");
            if (code.isBlank()) {
                throw new IllegalArgumentException("Promo code must not be blank");
            }
            if (activationLimit < 0) {
                throw new IllegalArgumentException("Activation limit must be non-negative");
            }
        }

        /**
         * Задаёт срок действия и переходит к шагу наград.
         *
         * @param expiresOn дата окончания; {@code null} — бессрочно
         * @return следующий шаг
         */
        public @NotNull ExpirationSelection expiration(@Nullable LocalDate expiresOn) {
            return new ExpirationSelection(
                    adminId, code, activationLimit, expiresOn, List.of());
        }

        /**
         * Возвращает на шаг выбора кода.
         *
         * @return предыдущий шаг
         */
        public @NotNull NameSelection back() {
            return new NameSelection(adminId, code);
        }
    }

    /**
     * Шаг выбора срока действия.
     *
     * @param adminId         идентификатор администратора
     * @param code            код промокода
     * @param activationLimit лимит активаций
     * @param expiresOn       дата окончания; {@code null} — бессрочно
     * @param rewards         уже добавленные награды
     */
    record ExpirationSelection(
            long adminId,
            @NotNull String code,
            int activationLimit,
            @Nullable LocalDate expiresOn,
            @NotNull List<PromoReward> rewards
    ) implements PromoDraft {

        /**
         * Создаёт шаг выбора срока.
         *
         * @throws NullPointerException     если код или список наград равны {@code null}
         * @throws IllegalArgumentException если код пустой или лимит отрицательный
         */
        public ExpirationSelection {
            Objects.requireNonNull(code, "Promo code must not be null");
            if (code.isBlank()) {
                throw new IllegalArgumentException("Promo code must not be blank");
            }
            if (activationLimit < 0) {
                throw new IllegalArgumentException("Activation limit must be non-negative");
            }
            Objects.requireNonNull(rewards, "Rewards must not be null");
            rewards = List.copyOf(rewards);
        }

        /**
         * Добавляет первую награду и переходит к шагу наград.
         *
         * @param reward награда
         * @return следующий шаг
         */
        public @NotNull RewardsSelection reward(@NotNull PromoReward reward) {
            Objects.requireNonNull(reward, "Reward must not be null");
            List<PromoReward> updated = new ArrayList<>(rewards);
            updated.add(reward);
            return new RewardsSelection(
                    adminId, code, activationLimit, expiresOn, new NonEmptyList<>(updated));
        }

        /**
         * Возвращает на шаг выбора лимита.
         *
         * @return предыдущий шаг
         */
        public @NotNull LimitSelection back() {
            return new LimitSelection(adminId, code, activationLimit);
        }
    }

    /**
     * Шаг добавления наград.
     *
     * @param adminId         идентификатор администратора
     * @param code            код промокода
     * @param activationLimit лимит активаций
     * @param expiresOn       дата окончания; {@code null} — бессрочно
     * @param rewards         добавленные награды
     */
    record RewardsSelection(
            long adminId,
            @NotNull String code,
            int activationLimit,
            @Nullable LocalDate expiresOn,
            @NotNull NonEmptyList<PromoReward> rewards
    ) implements PromoDraft {

        /**
         * Создаёт шаг добавления наград.
         *
         * @throws NullPointerException     если код или награды равны {@code null}
         * @throws IllegalArgumentException если код пустой или лимит отрицательный
         */
        public RewardsSelection {
            Objects.requireNonNull(code, "Promo code must not be null");
            if (code.isBlank()) {
                throw new IllegalArgumentException("Promo code must not be blank");
            }
            if (activationLimit < 0) {
                throw new IllegalArgumentException("Activation limit must be non-negative");
            }
            Objects.requireNonNull(rewards, "Rewards must not be null");
        }

        /**
         * Добавляет награду.
         *
         * @param reward награда
         * @return новый шаг с добавленной наградой
         */
        public @NotNull RewardsSelection add(@NotNull PromoReward reward) {
            Objects.requireNonNull(reward, "Reward must not be null");
            return new RewardsSelection(
                    adminId, code, activationLimit, expiresOn, rewards.add(reward));
        }

        /**
         * Завершает добавление наград и переходит к подтверждению.
         *
         * @return шаг подтверждения
         */
        public @NotNull Confirmation finish() {
            return new Confirmation(adminId, code, activationLimit, expiresOn, rewards);
        }

        /**
         * Возвращает на шаг выбора срока, сохраняя награды.
         *
         * @return предыдущий шаг
         */
        public @NotNull ExpirationSelection back() {
            return new ExpirationSelection(
                    adminId, code, activationLimit, expiresOn, rewards.toList());
        }
    }

    /**
     * Шаг подтверждения промокода.
     *
     * @param adminId         идентификатор администратора
     * @param code            код промокода
     * @param activationLimit лимит активаций
     * @param expiresOn       дата окончания; {@code null} — бессрочно
     * @param rewards         награды
     */
    record Confirmation(
            long adminId,
            @NotNull String code,
            int activationLimit,
            @Nullable LocalDate expiresOn,
            @NotNull NonEmptyList<PromoReward> rewards
    ) implements PromoDraft {

        /**
         * Создаёт шаг подтверждения.
         *
         * @throws NullPointerException     если код или награды равны {@code null}
         * @throws IllegalArgumentException если код пустой или лимит отрицательный
         */
        public Confirmation {
            Objects.requireNonNull(code, "Promo code must not be null");
            if (code.isBlank()) {
                throw new IllegalArgumentException("Promo code must not be blank");
            }
            if (activationLimit < 0) {
                throw new IllegalArgumentException("Activation limit must be non-negative");
            }
            Objects.requireNonNull(rewards, "Rewards must not be null");
        }

        /**
         * Создаёт промокод. Идентификатор присваивает репозиторий.
         *
         * @return промокод с нулевым идентификатором
         */
        public @NotNull PromoCode build() {
            return new PromoCode(
                    0L,
                    code,
                    activationLimit,
                    expiresOn,
                    true,
                    rewards.toList(),
                    0
            );
        }

        /**
         * Возвращает на шаг добавления наград.
         *
         * @return предыдущий шаг
         */
        public @NotNull RewardsSelection back() {
            return new RewardsSelection(adminId, code, activationLimit, expiresOn, rewards);
        }
    }
}
