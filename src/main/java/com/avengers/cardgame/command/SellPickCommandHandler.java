package com.avengers.cardgame.command;

import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.presentation.SellRenderer;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;

import java.util.Map;

/**
 * Обработчик команды /sell_pick (выбор карточки и вариантов цены).
 */
public class SellPickCommandHandler implements CommandHandler {

    /** Репозиторий героев. */
    private final HeroRepository heroRepository;

    /** Эмодзи игровой валюты. */
    private final String currencyEmoji;

    /** Экономические параметры редкостей. */
    private final Map<HeroRarity, RarityConfig> rarityConfigs;

    /** Загрузчик коллекции карточек. */
    private final InventoryLoader inventoryLoader;

    /** Рендерер выставления лота. */
    private final SellRenderer sellRenderer = new SellRenderer();

    /**
     * @param userCardRepository репозиторий карточек пользователей
     * @param heroRepository     репозиторий героев
     * @param currencyEmoji      эмодзи игровой валюты
     * @param rarityConfigs      экономические параметры редкостей
     */
    public SellPickCommandHandler(UserCardRepository userCardRepository, HeroRepository heroRepository,
                                  String currencyEmoji,
                                  Map<HeroRarity, RarityConfig> rarityConfigs) {
        this.heroRepository = heroRepository;
        this.currencyEmoji = currencyEmoji;
        this.rarityConfigs = rarityConfigs;
        this.inventoryLoader = new InventoryLoader(userCardRepository, heroRepository);
    }

    @Override
    public void handle(CommandContext context) {
        if (context.arguments().size() != 1) {
            context.bot().sendMessage(sellRenderer.renderInvalidHeroId(), context.chatId());
            return;
        }
        long heroId;
        try {
            heroId = Long.parseLong(context.arguments().getFirst());
        } catch (NumberFormatException exception) {
            context.bot().sendMessage(sellRenderer.renderInvalidHeroId(), context.chatId());
            return;
        }
        Hero hero = heroRepository.findById(heroId).orElse(null);
        if (hero == null) {
            context.bot().sendMessage(sellRenderer.renderUnknownHero(), context.chatId());
            return;
        }
        if (inventoryLoader.countCards(context.userId(), heroId) <= 0) {
            context.bot().sendMessage(sellRenderer.renderCardNotInCollection(), context.chatId());
            return;
        }

        RarityConfig rarityConfig = rarityConfigs.get(hero.rarity());
        if (rarityConfig == null) {
            throw new IllegalStateException("Missing rarity config for " + hero.rarity());
        }
        context.bot().sendMessage(sellRenderer.renderPrice(hero, rarityConfig.minPrice(), rarityConfig.maxPrice(),
                currencyEmoji), context.chatId());
    }
}
