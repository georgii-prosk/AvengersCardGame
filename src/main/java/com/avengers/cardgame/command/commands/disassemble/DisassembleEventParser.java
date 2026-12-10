package com.avengers.cardgame.command.commands.disassemble;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;

import java.util.List;
import java.util.Optional;

/**
 * Разбирает ввод пользователя в события сценария разбора.
 */
public final class DisassembleEventParser
        implements EventParser<DisassembleState, DisassembleEvent, DisassembleData> {

    @Override
    public Optional<DisassembleEvent> parse(
            DisassembleState state, DisassembleData data, UserInput input
    ) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "pick" -> firstLong(callback.args()).map(DisassembleEvent.Pick::new);
                case "page" -> parseInt(callback.args(), 0).map(DisassembleEvent.Page::new);
                case "qty" -> firstLong(callback.args())
                        .flatMap(heroId -> argument(callback.args(), 1)
                                .map(value -> new DisassembleEvent.Quantity(heroId, value)));
                case "confirm" -> firstLong(callback.args())
                        .flatMap(heroId -> parseInt(callback.args(), 1)
                                .map(quantity -> new DisassembleEvent.Confirm(heroId, quantity)));
                case "cancel" -> Optional.of(new DisassembleEvent.Cancel());
                default -> Optional.empty();
            };
        }

        String raw = input.raw().trim();
        if (state == DisassembleState.AWAIT_QUANTITY && data.heroId() != null) {
            return Optional.of(new DisassembleEvent.Quantity(data.heroId(), raw));
        }
        if (state == DisassembleState.CONFIRM
                && ("да".equalsIgnoreCase(raw) || "yes".equalsIgnoreCase(raw))
                && data.heroId() != null && data.quantity() != null) {
            return Optional.of(new DisassembleEvent.Confirm(data.heroId(), data.quantity()));
        }
        try {
            return Optional.of(new DisassembleEvent.Page(Integer.parseInt(raw)));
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
