package com.avengers.cardgame.command;

import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.presentation.MarketRenderer;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;
import com.avengers.cardgame.service.MarketService;

import java.util.List;

/**
 * Обработчик команды /market_mine (лоты текущего игрока).
 */
public class MarketMineCommandHandler implements CommandHandler {

    /** Сервис рынка. */
    private final MarketService marketService;

    /** Эмодзи игровой валюты. */
    private final String currencyEmoji;

    /** Рендерер рынка. */
    private final MarketRenderer marketRenderer = new MarketRenderer();

    /**
     * @param marketService сервис рынка
     * @param currencyEmoji эмодзи игровой валюты
     */
    public MarketMineCommandHandler(MarketService marketService, String currencyEmoji) {
        this.marketService = marketService;
        this.currencyEmoji = currencyEmoji;
    }

    @Override
    public void handle(CommandContext context) {
        List<MarketItemView> items = marketService.getUserListings(context.userId());
        context.bot().sendMessage(
                marketRenderer.renderUserListings(items, currencyEmoji), context.chatId());
    }
}
