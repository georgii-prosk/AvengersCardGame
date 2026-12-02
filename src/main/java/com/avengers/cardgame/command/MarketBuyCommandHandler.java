package com.avengers.cardgame.command;

import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.presentation.MarketRenderer;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;
import com.avengers.cardgame.service.MarketService;

import java.util.Optional;

/**
 * Обработчик команды /market_buy (показ подтверждения покупки лота).
 */
public class MarketBuyCommandHandler implements CommandHandler {

    /** Сервис рынка. */
    private final MarketService marketService;

    /** Игровая конфигурация. */
    private final GameConfig gameConfig;

    /** Рендерер рынка. */
    private final MarketRenderer marketRenderer = new MarketRenderer();

    /**
     * @param marketService сервис рынка
     * @param gameConfig    игровая конфигурация
     */
    public MarketBuyCommandHandler(MarketService marketService, GameConfig gameConfig) {
        this.marketService = marketService;
        this.gameConfig = gameConfig;
    }

    @Override
    public void handle(CommandContext context) {
        if (context.arguments().size() != 1) {
            context.bot().sendMessage(marketRenderer.renderInvalidListingId(), context.chatId());
            return;
        }
        long listingId;
        try {
            listingId = Long.parseLong(context.arguments().getFirst());
        } catch (NumberFormatException exception) {
            context.bot().sendMessage(marketRenderer.renderInvalidListingId(), context.chatId());
            return;
        }

        Optional<MarketItemView> listing = marketService.getListing(listingId);
        if (listing.isEmpty()) {
            context.bot().sendMessage(marketRenderer.renderListingUnavailable(), context.chatId());
            return;
        }
        MarketItemView item = listing.get();
        if (item.listing().sellerId() == context.userId()) {
            context.bot().sendMessage(marketRenderer.renderOwnListing(), context.chatId());
            return;
        }
        context.bot().sendMessage(
                marketRenderer.renderBuyConfirmation(item, gameConfig.currencyEmoji()),
                context.chatId());
    }
}
