package com.avengers.cardgame.command.commands.deck;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.model.Deck;

import java.util.List;
import java.util.Optional;

/**
 * Разбирает ввод пользователя в события настройки колоды.
 */
public final class DeckEventParser implements EventParser<DeckState, DeckEvent, DeckData> {

    @Override
    public Optional<DeckEvent> parse(DeckState state, DeckData data, UserInput input) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "slot" -> firstInt(callback.args())
                        .filter(this::validSlot)
                        .map(DeckEvent.SelectSlot::new);
                case "clear" -> firstInt(callback.args())
                        .filter(this::validSlot)
                        .map(DeckEvent.ClearSlot::new);
                case "card" -> firstLong(callback.args()).map(DeckEvent.PickCard::new);
                case "page" -> firstInt(callback.args())
                        .filter(page -> page > 0)
                        .map(DeckEvent.Page::new);
                case "back" -> Optional.of(new DeckEvent.Back());
                default -> Optional.empty();
            };
        }

        String raw = input.raw().trim();
        if (isBack(raw)) {
            return Optional.of(new DeckEvent.Back());
        }
        if (state == DeckState.BROWSING) {
            return positiveInt(raw).filter(this::validSlot).map(DeckEvent.SelectSlot::new);
        }
        if (state == DeckState.CHOOSING_CARD) {
            return positiveInt(raw).map(DeckEvent.Page::new);
        }
        return Optional.empty();
    }

    private boolean validSlot(int slot) {
        return slot >= 1 && slot <= Deck.SLOT_COUNT;
    }

    private boolean isBack(String raw) {
        return "назад".equalsIgnoreCase(raw) || "back".equalsIgnoreCase(raw);
    }

    private Optional<Integer> positiveInt(String raw) {
        try {
            int value = Integer.parseInt(raw);
            return value > 0 ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Integer> firstInt(List<String> args) {
        if (args.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(args.getFirst()));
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
