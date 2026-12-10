package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;

import java.util.Optional;

/**
 * Разбирает ввод администратора в события списка промокодов.
 */
public final class PromoAdminEventParser
        implements EventParser<PromoAdminState, PromoAdminEvent, PromoAdminData> {

    @Override
    public Optional<PromoAdminEvent> parse(
            PromoAdminState state,
            PromoAdminData data,
            UserInput input
    ) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "toggle" -> callback.args().isEmpty()
                        ? Optional.empty()
                        : Optional.of(new PromoAdminEvent.Toggle(callback.args().getFirst()));
                case "refresh" -> Optional.of(new PromoAdminEvent.Refresh());
                default -> Optional.empty();
            };
        }
        String raw = input.raw().trim();
        return "обновить".equalsIgnoreCase(raw) || "refresh".equalsIgnoreCase(raw)
                ? Optional.of(new PromoAdminEvent.Refresh())
                : Optional.empty();
    }
}
