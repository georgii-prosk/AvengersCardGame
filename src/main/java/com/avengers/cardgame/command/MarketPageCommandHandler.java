package com.avengers.cardgame.command;

import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.presentation.MarketRenderer;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;
import com.avengers.cardgame.service.MarketService;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;

/**
 * Обработчик команды /market_page (переключение страницы рынка с фильтром).
 */
public class MarketPageCommandHandler implements CommandHandler {

    /** Логгер. */
    private final Logger log = LoggerFactory.getLogger(MarketPageCommandHandler.class);

    /** Первая страница. */
    private static final int FIRST_PAGE = 1;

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
    public MarketPageCommandHandler(MarketService marketService, GameConfig gameConfig) {
        this.marketService = marketService;
        this.gameConfig = gameConfig;
    }

    @Override
    public void handle(CommandContext context) {
        List<String> arguments = context.arguments();
        String filter = MarketRenderer.ALL_FILTER;
        int page = FIRST_PAGE;
        if (arguments.size() == 1 && !arguments.getFirst().isBlank()) {
            try {
                page = Integer.parseInt(arguments.getFirst());
            } catch (NumberFormatException exception) {
                filter = arguments.getFirst();
            }
        } else if (arguments.size() >= 2) {
            filter = arguments.get(0);
            try {
                page = Integer.parseInt(arguments.get(1));
            } catch (NumberFormatException exception) {
                context.bot().sendMessage(marketRenderer.renderInvalidPage(), context.chatId());
                return;
            }
        }

        HeroRarity rarity;
        try {
            rarity = parseFilter(filter);
        } catch (IllegalArgumentException exception) {
            log.error("Unknown market filter argument: {}", context.arguments(), exception);
            return;
        }
        sendPage(context, rarity, page);
    }

    /**
     * Разбирает код фильтра.
     *
     * @param filter код фильтра
     * @return редкость или {@code null} для всех редкостей
     * @throws IllegalArgumentException если фильтр неизвестен
     */
    @Nullable
    private HeroRarity parseFilter(String filter) {
        String normalized = filter == null ? "" : filter.trim().toUpperCase(Locale.ROOT);
        if (normalized.isBlank() || MarketRenderer.ALL_FILTER.equals(normalized)) {
            return null;
        }
        return HeroRarity.valueOf(normalized);
    }

    /**
     * Отправляет страницу рынка.
     *
     * @param context контекст команды
     * @param rarity  фильтр редкости или {@code null}
     * @param page    номер страницы
     */
    private void sendPage(CommandContext context, @Nullable HeroRarity rarity, int page) {
        String filterCode = rarity == null ? MarketRenderer.ALL_FILTER : rarity.name();
        List<MarketItemView> items = marketService.getActiveListings(rarity);
        context.bot().sendMessage(marketRenderer.renderMarket(
                items, page, gameConfig.currencyEmoji(), filterCode), context.chatId());
    }
}
