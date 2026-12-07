package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;

import java.util.Optional;

/**
 * Разбирает ввод администратора в события мастера промокода.
 */
public final class PromoCreateEventParser
        implements EventParser<PromoCreateState, PromoCreateEvent, PromoCreateData> {

    @Override
    public Optional<PromoCreateEvent> parse(
            PromoCreateState state,
            PromoCreateData data,
            UserInput input
    ) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "finish" -> Optional.of(new PromoCreateEvent.Finish());
                case "confirm" -> Optional.of(new PromoCreateEvent.Confirm());
                case "back" -> Optional.of(new PromoCreateEvent.Back());
                case "cancel" -> Optional.of(new PromoCreateEvent.Cancel());
                default -> Optional.empty();
            };
        }

        String value = input.raw().trim();
        if (value.isEmpty()) {
            return Optional.empty();
        }
        if ("назад".equalsIgnoreCase(value)) {
            return Optional.of(new PromoCreateEvent.Back());
        }
        if ("готово".equalsIgnoreCase(value)) {
            return Optional.of(new PromoCreateEvent.Finish());
        }
        if ("да".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value)) {
            return Optional.of(new PromoCreateEvent.Confirm());
        }
        if ("нет".equalsIgnoreCase(value) || "no".equalsIgnoreCase(value)) {
            return Optional.of(new PromoCreateEvent.Cancel());
        }
        return Optional.of(new PromoCreateEvent.Value(value));
    }
}
