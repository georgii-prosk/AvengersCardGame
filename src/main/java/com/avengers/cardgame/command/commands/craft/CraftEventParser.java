package com.avengers.cardgame.command.commands.craft;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.model.HeroRarity;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Разбирает ввод пользователя в события сценария крафта.
 */
public final class CraftEventParser implements EventParser<CraftState, CraftEvent, CraftData> {

    @Override
    public Optional<CraftEvent> parse(CraftState state, CraftData data, UserInput input) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "rarity" -> firstArgument(callback.args()).flatMap(this::parseRarity)
                        .map(CraftEvent.Rarity::new);
                case "confirm" -> Optional.ofNullable(data.rarity()).map(CraftEvent.Confirm::new);
                case "cancel" -> Optional.of(new CraftEvent.Cancel());
                default -> Optional.empty();
            };
        }

        String raw = input.raw().trim();
        if (state == CraftState.SELECT_RARITY) {
            return parseRarity(raw).map(CraftEvent.Rarity::new);
        }
        if (state == CraftState.CONFIRM
                && ("да".equalsIgnoreCase(raw) || "yes".equalsIgnoreCase(raw))
                && data.rarity() != null) {
            return Optional.of(new CraftEvent.Confirm(data.rarity()));
        }
        return Optional.empty();
    }

    private Optional<HeroRarity> parseRarity(String value) {
        try {
            return Optional.of(HeroRarity.valueOf(value.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private Optional<String> firstArgument(List<String> args) {
        return args.isEmpty() ? Optional.empty() : Optional.of(args.getFirst());
    }
}
