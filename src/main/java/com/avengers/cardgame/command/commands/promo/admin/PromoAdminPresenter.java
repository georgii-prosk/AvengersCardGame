package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.PromoCode;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Формирует сообщения админского списка промокодов.
 */
public final class PromoAdminPresenter {

    /**
     * Формирует список промокодов с кнопками переключения.
     *
     * @param promoCodes промокоды
     * @param runtime    контекст выполнения
     * @return сообщение
     */
    public Message list(List<PromoCode> promoCodes, CommandRuntime runtime) {
        if (promoCodes.isEmpty()) {
            return new Message("Промокодов пока нет. Создайте: /promo_create");
        }
        String body = promoCodes.stream()
                .map(this::describe)
                .collect(Collectors.joining("\n"));
        List<List<Button>> buttons = promoCodes.stream()
                .map(promoCode -> List.of(new Button(
                        (promoCode.active() ? "✅ " : "⛔ ") + promoCode.code(),
                        runtime.callbacks().callback("toggle", promoCode.code()))))
                .toList();
        return new Message("""
                🎟 Промокоды:

                %s

                Нажмите на кнопку, чтобы включить или выключить промокод.""".formatted(body),
                buttons);
    }

    /**
     * Формирует описание промокода.
     *
     * @param promoCode промокод
     * @return описание
     */
    private String describe(PromoCode promoCode) {
        String status = promoCode.active() ? "активен" : "отключён";
        String limit = promoCode.hasUnlimitedActivations()
                ? "без лимита"
                : "из " + promoCode.activationLimit();
        String expiry = promoCode.expiresOn() == null
                ? "бессрочно"
                : "до " + promoCode.expiresOn();
        return "• %s — %s, активаций: %d %s, %s".formatted(
                promoCode.code(),
                status,
                promoCode.activationCount(),
                limit,
                expiry);
    }
}
