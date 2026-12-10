package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.HeroService;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Собирает колоду бота из героев допустимых редкостей.
 */
public class BotDeckFactory {

    private final HeroService heroService;
    private final Random random;

    /**
     * @param heroService сервис героев
     * @param random      источник случайности
     */
    public BotDeckFactory(@NotNull HeroService heroService, @NotNull Random random) {
        this.heroService = Objects.requireNonNull(heroService, "Hero service must not be null");
        this.random = Objects.requireNonNull(random, "Random must not be null");
    }

    /**
     * Создаёт колоду бота для указанного уровня.
     *
     * @param level настройки уровня бота
     * @return карточки бота в порядке слотов
     */
    public @NotNull List<Hero> create(@NotNull BotLevelConfig level) {
        Objects.requireNonNull(level, "Bot level must not be null");
        int min = level.minRarity().ordinal();
        int max = level.maxRarity().ordinal();
        List<Hero> deck = new ArrayList<>(Deck.SLOT_COUNT);
        for (int slot = 0; slot < Deck.SLOT_COUNT; slot++) {
            HeroRarity rarity = HeroRarity.values()[min + random.nextInt(max - min + 1)];
            if (!level.includes(rarity)) {
                throw new IllegalStateException(
                        "Bot deck rarity is outside level range: " + rarity);
            }
            deck.add(heroService.getRandomHero(rarity)
                    .orElseThrow(() -> new IllegalStateException(
                            "No heroes for rarity " + rarity)));
        }
        return deck;
    }
}
