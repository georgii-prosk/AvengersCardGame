package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Награда промокода.
 * <p>
 * Один и тот же тип используется и в конфигурации промокода, и для
 * фактически выданных наград. При активации случайная награда
 * {@link RarityReward} разрешается сервисом в конкретного героя
 * {@link HeroReward}, поэтому в выданных наградах остаются только
 * известные значения.
 */
public sealed interface PromoReward
        permits PromoReward.Gems, PromoReward.Shards, PromoReward.HeroReward, PromoReward.RarityReward {

    /**
     * Награда валютой.
     *
     * @param amount количество валюты
     */
    record Gems(int amount) implements PromoReward {

        /**
         * Создаёт награду с проверкой инвариантов.
         *
         * @throws IllegalArgumentException если количество не положительное
         */
        public Gems {
            if (amount <= 0) {
                throw new IllegalArgumentException("Gems amount must be positive");
            }
        }
    }

    /**
     * Награда кусочками.
     *
     * @param amount количество кусочков
     */
    record Shards(int amount) implements PromoReward {

        /**
         * Создаёт награду с проверкой инвариантов.
         *
         * @throws IllegalArgumentException если количество не положительное
         */
        public Shards {
            if (amount <= 0) {
                throw new IllegalArgumentException("Shards amount must be positive");
            }
        }
    }

    /**
     * Награда конкретным героем.
     *
     * @param hero выдаваемый герой
     */
    record HeroReward(@NotNull Hero hero) implements PromoReward {

        /**
         * Создаёт награду с проверкой инвариантов.
         *
         * @throws NullPointerException если герой равен {@code null}
         */
        public HeroReward {
            Objects.requireNonNull(hero, "Reward hero must not be null");
        }
    }

    /**
     * Награда случайным героем заданной редкости.
     * <p>
     * Используется в конфигурации промокода; при активации заменяется
     * на {@link HeroReward} с фактически выданным героем.
     *
     * @param rarity требуемая редкость
     */
    record RarityReward(@NotNull HeroRarity rarity) implements PromoReward {

        /**
         * Создаёт награду с проверкой инвариантов.
         *
         * @throws NullPointerException если редкость равна {@code null}
         */
        public RarityReward {
            Objects.requireNonNull(rarity, "Reward rarity must not be null");
        }
    }
}
