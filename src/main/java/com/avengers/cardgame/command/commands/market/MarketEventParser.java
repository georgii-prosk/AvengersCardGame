package com.avengers.cardgame.command.commands.market;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.MarketRenderer;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Разбирает ввод пользователя в события рынка.
 */
public final class MarketEventParser
        implements EventParser<MarketState, MarketEvent, MarketData> {

    @Override
    public Optional<MarketEvent> parse(MarketState state, MarketData data, UserInput input) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "page" -> argument(callback.args(), 0)
                        .flatMap(filter -> secondInt(callback.args())
                                .map(page -> new MarketEvent.Page(filter, page)));
                case "filter" -> argument(callback.args(), 0).map(MarketEvent.Filter::new);
                case "mine" -> Optional.of(new MarketEvent.Mine());
                case "back" -> Optional.of(new MarketEvent.Back());
                case "cancel" -> Optional.of(new MarketEvent.Cancel());
                case "buy" -> firstLong(callback.args()).map(MarketEvent.Buy::new);
                case "confirm" -> firstLong(callback.args()).map(MarketEvent.Confirm::new);
                case "cancel_listing" -> firstLong(callback.args())
                        .map(MarketEvent.CancelListing::new);
                default -> Optional.empty();
            };
        }

        String raw = input.raw().trim();
        if (state == MarketState.CONFIRM_BUY && data.listingId() != null
                && ("да".equalsIgnoreCase(raw) || "yes".equalsIgnoreCase(raw))) {
            return Optional.of(new MarketEvent.Confirm(data.listingId()));
        }
        if (state == MarketState.USER_LISTINGS
                && ("назад".equalsIgnoreCase(raw) || "back".equalsIgnoreCase(raw))) {
            return Optional.of(new MarketEvent.Back());
        }
        if (state == MarketState.BROWSING) {
            try {
                return Optional.of(new MarketEvent.Page(data.filter(), Integer.parseInt(raw)));
            } catch (NumberFormatException exception) {
                // Не число — возможно, фильтр по редкости.
            }
            if (raw.equalsIgnoreCase("ALL") || raw.equalsIgnoreCase("все")) {
                return Optional.of(new MarketEvent.Filter(MarketRenderer.ALL_FILTER));
            }
            try {
                return Optional.of(new MarketEvent.Filter(
                        HeroRarity.valueOf(raw.toUpperCase(Locale.ROOT)).name()));
            } catch (IllegalArgumentException exception) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private Optional<String> argument(List<String> args, int index) {
        return args.size() <= index ? Optional.empty() : Optional.of(args.get(index));
    }

    private Optional<Integer> secondInt(List<String> args) {
        if (args.size() < 2) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(args.get(1)));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Long> firstLong(List<String> args) {
        if (args.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(args.getFirst()));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
