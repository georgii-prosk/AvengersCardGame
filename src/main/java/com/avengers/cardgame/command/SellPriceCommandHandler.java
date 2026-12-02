package com.avengers.cardgame.command;

import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.SellRenderer;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;
import com.avengers.cardgame.service.command.CommandArguments;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Обработчик команды /sell_price (подтверждение выбранной цены).
 */
public class SellPriceCommandHandler implements CommandHandler {

    /** Репозиторий героев. */
    private final HeroRepository heroRepository;

    /** Эмодзи игровой валюты. */
    private final String currencyEmoji;

    /** Комиссия рынка в процентах. */
    private final int marketCommissionPercent;

    /** Экономические параметры редкостей. */
    private final Map<HeroRarity, RarityConfig> rarityConfigs;

    /** Рендерер выставления лота. */
    private final SellRenderer sellRenderer = new SellRenderer();

    /**
     * @param heroRepository          репозиторий героев
     * @param currencyEmoji           эмодзи игровой валюты
     * @param marketCommissionPercent комиссия рынка в процентах
     * @param rarityConfigs           экономические параметры редкостей
     */
    public SellPriceCommandHandler(HeroRepository heroRepository, String currencyEmoji,
                                   int marketCommissionPercent,
                                   Map<HeroRarity, RarityConfig> rarityConfigs) {
        this.heroRepository = heroRepository;
        this.currencyEmoji = currencyEmoji;
        this.marketCommissionPercent = marketCommissionPercent;
        this.rarityConfigs = rarityConfigs;
    }

    @Override
    public void handle(CommandContext context) {
        List<String> parts = CommandArguments.splitParts(context.argument());
        Optional<Long> heroId = parts.size() == 2
                ? CommandArguments.parseId(parts.getFirst())
                : Optional.empty();
        Optional<Integer> price = parts.size() == 2
                ? CommandArguments.parseNumber(parts.getLast())
                : Optional.empty();
        if (heroId.isEmpty() || price.isEmpty()) {
            context.bot().sendMessage(sellRenderer.renderInvalidPriceArguments(), context.chatId());
            return;
        }
        int priceValue = price.get();
        Hero hero = heroRepository.findById(heroId.get()).orElse(null);
        if (hero == null) {
            context.bot().sendMessage(sellRenderer.renderUnknownHero(), context.chatId());
            return;
        }
        RarityConfig rarityConfig = rarityConfigs.get(hero.rarity());
        if (rarityConfig == null) {
            throw new IllegalStateException("Missing rarity config for " + hero.rarity());
        }
        int minPrice = rarityConfig.minPrice();
        int maxPrice = rarityConfig.maxPrice();
        if (priceValue < minPrice || priceValue > maxPrice) {
            context.bot().sendMessage(sellRenderer.renderInvalidPrice(
                    minPrice, maxPrice, currencyEmoji), context.chatId());
            return;
        }

        int sellerAmount = priceValue - priceValue * marketCommissionPercent / 100;
        context.bot().sendMessage(sellRenderer.renderConfirmation(hero, priceValue, sellerAmount,
                marketCommissionPercent, currencyEmoji), context.chatId());
    }
}
