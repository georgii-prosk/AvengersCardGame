package com.avengers.cardgame.config;

import com.avengers.cardgame.model.HeroRarity;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Настройки одного уровня бота.
 * <p>
 * Уровень описывает имя бота, допустимый диапазон редкостей для его колоды
 * и награды игроку за победу и поражение. Все значения задаются в конфигурации,
 * в коде не зашиваются.
 *
 * @param name      отображаемое имя бота
 * @param minRarity минимальная допустимая редкость карточек бота
 * @param maxRarity максимальная допустимая редкость карточек бота
 * @param winGems   количество валюты за победу игрока над ботом
 * @param lossGems  количество валюты за поражение игрока от бота
 */
public record BotLevelConfig(
        @NotNull String name,
        @NotNull HeroRarity minRarity,
        @NotNull HeroRarity maxRarity,
        int winGems,
        int lossGems
) {

    /**
     * Создаёт настройки уровня бота с проверкой инвариантов.
     *
     * @throws IllegalArgumentException если имя пустое, диапазон редкостей
     *                                  задан в обратном порядке или награды отрицательные
     */
    public BotLevelConfig {
        Objects.requireNonNull(name, "Bot name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Bot name must not be blank");
        }
        Objects.requireNonNull(minRarity, "Minimum rarity must not be null");
        Objects.requireNonNull(maxRarity, "Maximum rarity must not be null");
        if (minRarity.ordinal() > maxRarity.ordinal()) {
            throw new IllegalArgumentException("Minimum rarity must not exceed maximum rarity");
        }
        if (winGems < 0) {
            throw new IllegalArgumentException("Bot win gems must be non-negative");
        }
        if (lossGems < 0) {
            throw new IllegalArgumentException("Bot loss gems must be non-negative");
        }
    }

    /**
     * Проверяет, входит ли редкость в допустимый диапазон уровня.
     *
     * @param rarity проверяемая редкость
     * @return {@code true}, если редкость входит в диапазон
     */
    public boolean includes(@NotNull HeroRarity rarity) {
        Objects.requireNonNull(rarity, "Rarity must not be null");
        return rarity.ordinal() >= minRarity.ordinal() && rarity.ordinal() <= maxRarity.ordinal();
    }
}
