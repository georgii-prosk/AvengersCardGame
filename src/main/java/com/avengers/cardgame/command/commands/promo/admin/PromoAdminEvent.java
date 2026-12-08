package com.avengers.cardgame.command.commands.promo.admin;

/**
 * События админского списка промокодов.
 */
public sealed interface PromoAdminEvent
        permits PromoAdminEvent.Toggle, PromoAdminEvent.Refresh {

    /**
     * Переключение активности промокода.
     *
     * @param code код промокода
     */
    record Toggle(String code) implements PromoAdminEvent {
    }

    /**
     * Обновление списка.
     */
    record Refresh() implements PromoAdminEvent {
    }
}
