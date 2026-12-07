package com.avengers.cardgame.command.commands.sell;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;

import java.util.List;
import java.util.Optional;

/**
 * Разбирает ввод пользователя в события сценария продажи.
 */
public final class SellEventParser implements EventParser<SellState, SellEvent, SellData> {

    @Override
    public Optional<SellEvent> parse(SellState state, SellData data, UserInput input) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "pick" -> firstLong(callback.args()).map(SellEvent.Pick::new);
                case "page" -> parseInt(callback.args(), 0).map(SellEvent.Page::new);
                case "price" -> firstLong(callback.args())
                        .flatMap(heroId -> parseInt(callback.args(), 1)
                                .map(price -> new SellEvent.Price(heroId, price)));
                case "confirm" -> firstLong(callback.args())
                        .flatMap(heroId -> parseInt(callback.args(), 1)
                                .map(price -> new SellEvent.Confirm(heroId, price)));
                case "cancel" -> Optional.of(new SellEvent.Cancel());
                default -> Optional.empty();
            };
        }

        String raw = input.raw().trim();
        if (state == SellState.AWAIT_PRICE && data.heroId() != null) {
            try {
                return Optional.of(new SellEvent.Price(data.heroId(), Integer.parseInt(raw)));
            } catch (NumberFormatException exception) {
                return Optional.empty();
            }
        }
        if (state == SellState.CONFIRM
                && ("да".equalsIgnoreCase(raw) || "yes".equalsIgnoreCase(raw))
                && data.heroId() != null && data.price() != null) {
            return Optional.of(new SellEvent.Confirm(data.heroId(), data.price()));
        }
        try {
            return Optional.of(new SellEvent.Page(Integer.parseInt(raw)));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<String> argument(List<String> args, int index) {
        return args.size() <= index ? Optional.empty() : Optional.of(args.get(index));
    }

    private Optional<Integer> parseInt(List<String> args, int index) {
        return argument(args, index).flatMap(value -> {
            try {
                return Optional.of(Integer.parseInt(value));
            } catch (NumberFormatException exception) {
                return Optional.empty();
            }
        });
    }

    private Optional<Long> firstLong(List<String> args) {
        return args.isEmpty() ? Optional.empty() : parseLong(args.getFirst());
    }

    private Optional<Long> parseLong(String value) {
        try {
            return Optional.of(Long.parseLong(value));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
