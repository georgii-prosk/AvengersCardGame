package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.Cooldown;
import com.avengers.cardgame.service.CraftResult;
import com.avengers.cardgame.service.DailyRewardResult;
import com.avengers.cardgame.service.DeckService;
import com.avengers.cardgame.service.DisassembleResult;
import com.avengers.cardgame.service.HeroService;
import com.avengers.cardgame.service.Success;
import com.avengers.cardgame.service.UserService;
import org.jetbrains.annotations.NotNull;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Реализация {@link CardService}.
 */
public class CardServiceImpl implements CardService {
    /** Минимальное количество карточек, выдаваемых за одну ежедневную награду. */
    private static final int MIN_DAILY_CARDS = 1;

    /** Максимальное количество карточек, выдаваемых за одну ежедневную награду. */
    private static final int MAX_DAILY_CARDS = 3;


    /** Сервис пользователей. */
    private final UserService userService;
    /** Репозиторий карточек пользователей. */
    private final UserCardRepository userCardRepository;
    /** Сервис колод. */
    private final DeckService deckService;
    /** Сервис героев. */
    private final HeroService heroService;
    /** Репозиторий героев. */
    private final HeroRepository heroRepository;
    /** Время ожидания между командами /daily. */
    private final Duration dailyCooldown;
    /** Экономические параметры редкостей. */
    private final Map<HeroRarity, RarityConfig> rarityConfigs;
    /** Источник случайности. */
    private final Random random;
    /** Часы для отслеживания времени кулдауна. */
    private final Clock clock;

    /**
     * @param userService сервис пользователей
     * @param userCardRepository репозиторий карточек
     * @param deckService сервис колод
     * @param heroService сервис героев
     * @param heroRepository репозиторий героев
     * @param dailyCooldown время ожидания между командами /daily
     * @param rarityConfigs экономические параметры редкостей
     * @param random генератор случайных чисел
     * @param clock часы
     */
    public CardServiceImpl(UserService userService, UserCardRepository userCardRepository,
                           DeckService deckService,
                           HeroService heroService, HeroRepository heroRepository,
                           Duration dailyCooldown, Map<HeroRarity, RarityConfig> rarityConfigs,
                           Random random, Clock clock) {
        this.userService = userService;
        this.userCardRepository = userCardRepository;
        this.deckService = deckService;
        this.heroService = heroService;
        this.heroRepository = heroRepository;
        this.dailyCooldown = dailyCooldown;
        this.rarityConfigs = rarityConfigs;
        this.random = random;
        this.clock = clock;
    }

    @Override
    public synchronized DailyRewardResult grantDaily(long userId) throws UserNotFoundException {
        // Метод синхронизирован для предотвращения состояния гонки (check-then-act):
        // без этого два параллельных запроса от одного пользователя могли бы
        // одновременно пройти проверку кулдауна и выдать награду дважды.

        User user = userService.getByUserId(userId);
        LocalDateTime now = LocalDateTime.now(clock);

        Duration remaining = timeUntilNextClaim(user.lastDailyAt(), now);
        if (remaining != null) {
            return new Cooldown(remaining);
        }

        // Генерируем от 1 до 3 карточек
        int amount = MIN_DAILY_CARDS + random.nextInt(MAX_DAILY_CARDS - MIN_DAILY_CARDS + 1);
        List<Hero> heroes = new ArrayList<>(amount);
        for (int index = 0; index < amount; index++) {
            Hero hero = heroService.getRandomHero()
                    .orElseThrow(() -> new IllegalStateException("No heroes available in repository"));
            userCardRepository.addCard(userId, hero.id());
            heroes.add(hero);
        }

        userService.updateLastDailyAt(userId, now);
        return new Success(heroes);
    }

    @Override
    public DisassembleResult disassemble(long userId, long heroId, int count) throws AppException {
        if (count <= 0) {
            throw new IllegalArgumentException("Count to disassemble must be positive");
        }
        Hero hero = heroRepository.findById(heroId)
                .orElseThrow(() -> new IllegalArgumentException("Hero not found: " + heroId));

        int available = Math.max(0, availableCopies(userId, heroId));
        if (count > available) {
            throw new NotEnoughCardsException(heroId, count, available);
        }
        RarityConfig rarityConfig = rarityConfigs.get(hero.rarity());
        if (rarityConfig == null) {
            throw new IllegalStateException("Missing rarity config for " + hero.rarity());
        }
        int shardsGained = rarityConfig.shardsYield() * count;
        int shardsBalance = userCardRepository.disassemble(userId, heroId, count, shardsGained);

        return new DisassembleResult(hero, count, shardsGained, shardsBalance);
    }

    @Override
    public @NotNull CraftResult craft(long userId, @NotNull HeroRarity rarity) throws AppException {
        RarityConfig rarityConfig = rarityConfigs.get(rarity);
        if (rarityConfig == null) {
            throw new IllegalStateException("Missing rarity config for " + rarity);
        }
        int craftCost = rarityConfig.craftCost();
        Hero hero = heroService.getRandomHero(rarity)
                .orElseThrow(() -> new IllegalStateException("No heroes available for rarity " + rarity));

        int shardsBalance = userCardRepository.craft(userId, hero.id(), craftCost);

        return new CraftResult(hero, craftCost, shardsBalance);
    }

    /**
     * Считает свободные копии карточки с учётом занятых слотов колоды.
     *
     * @param userId идентификатор игрока
     * @param heroId идентификатор героя
     * @return количество копий, доступных для разбора
     */
    private int availableCopies(long userId, long heroId) {
        Deck deck = deckService.getDeck(userId);
        int occupied = 0;
        for (int slot = 1; slot <= Deck.SLOT_COUNT; slot++) {
            if (deck.heroIdAt(slot).filter(id -> id == heroId).isPresent()) {
                occupied++;
            }
        }
        return userCardRepository.countByUserIdAndHeroId(userId, heroId) - occupied;
    }

    /**
     * Проверяет, истёк ли кулдаун.
     * @return оставшееся время или null, если награда доступна
     */
    private Duration timeUntilNextClaim(LocalDateTime lastDailyAt, LocalDateTime now) {
        if (lastDailyAt == null) return null;
        Duration elapsed = Duration.between(lastDailyAt, now);
        return elapsed.compareTo(dailyCooldown) >= 0 ? null : dailyCooldown.minus(elapsed);
    }
}