package com.avengers.cardgame.command.commands.inventory;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;

import java.util.List;
import java.util.Optional;

/**
 * Разбирает ввод пользователя в события инвентаря.
 */
public final class InventoryEventParser
        implements EventParser<InventoryState, InventoryEvent, InventoryData> {

    @Override
    public Optional<InventoryEvent> parse(
            InventoryState state, InventoryData data, UserInput input
    ) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "page" -> firstInt(callback.args()).map(InventoryEvent.Page::new);
                case "card" -> firstLong(callback.args()).map(InventoryEvent.Card::new);
                case "back" -> Optional.of(new InventoryEvent.Back());
                default -> Optional.empty();
            };
        }

        try {
            return Optional.of(new InventoryEvent.Page(Integer.parseInt(input.raw().trim())));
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
