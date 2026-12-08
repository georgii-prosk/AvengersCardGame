package com.avengers.cardgame.service;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.fakes.ScriptedRandom;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.impl.BotDeckFactory;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

/**
 * Тесты для {@link BotDeckFactory}.
 */
class BotDeckFactoryTest {

    @Test
    @DisplayName("Собирает карточки из допустимого диапазона редкостей")
    void createsCardsFromRarityRange() {
        BotDeckFactory factory = new BotDeckFactory(
                new StubHeroService(true), new ScriptedRandom(0, 1, 0));

        List<Hero> deck = factory.create(level(HeroRarity.COMMON, HeroRarity.RARE));

        Assertions.assertEquals(3, deck.size());
        Assertions.assertEquals(HeroRarity.COMMON, deck.get(0).rarity());
        Assertions.assertEquals(HeroRarity.RARE, deck.get(1).rarity());
        Assertions.assertEquals(HeroRarity.COMMON, deck.get(2).rarity());
    }

    @Test
    @DisplayName("Поддерживает уровень с одной редкостью")
    void supportsSingleRarity() {
        BotDeckFactory factory = new BotDeckFactory(
                new StubHeroService(true), new ScriptedRandom(0, 0, 0));

        List<Hero> deck = factory.create(level(HeroRarity.EPIC, HeroRarity.EPIC));

        Assertions.assertTrue(deck.stream()
                .allMatch(hero -> hero.rarity() == HeroRarity.EPIC));
    }

    @Test
    @DisplayName("Сообщает об отсутствии героев нужной редкости")
    void failsWhenRarityHasNoHeroes() {
        BotDeckFactory factory = new BotDeckFactory(
                new StubHeroService(false), new ScriptedRandom(0, 0, 0));

        Assertions.assertThrows(IllegalStateException.class,
                () -> factory.create(level(HeroRarity.COMMON, HeroRarity.COMMON)));
    }

    private BotLevelConfig level(HeroRarity min, HeroRarity max) {
        return new BotLevelConfig("Bot", min, max, 10, 0);
    }

    private record StubHeroService(boolean hasHeroes) implements HeroService {

        @Override
        public Optional<Hero> getRandomHero() {
            throw new UnsupportedOperationException("Not used in bot deck tests");
        }

        @Override
        public Optional<Hero> getRandomHero(@NotNull HeroRarity rarity) {
            if (!hasHeroes) {
                return Optional.empty();
            }
            return Optional.of(new Hero(
                    rarity.ordinal() + 1L,
                    rarity.name(),
                    rarity,
                    1,
                    1,
                    1,
                    ""));
        }
    }
}
