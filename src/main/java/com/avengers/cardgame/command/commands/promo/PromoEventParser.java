package com.avengers.cardgame.command.commands.promo;

import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;

import java.util.Optional;

/**
 * Разбирает ввод пользователя в события активации промокода.
 */
public final class PromoEventParser implements EventParser<PromoState, PromoEvent, PromoData> {

    @Override
    public Optional<PromoEvent> parse(PromoState state, PromoData data, UserInput input) {
        if (input.source() == UserInput.Source.CALLBACK) {
            return Optional.empty();
        }
        String code = input.raw().trim();
        return code.isEmpty() ? Optional.empty() : Optional.of(new PromoEvent(code));
    }
}
