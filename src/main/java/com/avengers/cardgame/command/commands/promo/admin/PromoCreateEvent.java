package com.avengers.cardgame.command.commands.promo.admin;

/**
 * События мастера создания промокода.
 */
public sealed interface PromoCreateEvent
        permits PromoCreateEvent.Value, PromoCreateEvent.Finish,
        PromoCreateEvent.Confirm, PromoCreateEvent.Back, PromoCreateEvent.Cancel {

    /**
     * Текстовое значение шага.
     *
     * @param value введённое значение
     */
    record Value(String value) implements PromoCreateEvent {
    }

    /**
     * Завершение добавления наград.
     */
    record Finish() implements PromoCreateEvent {
    }

    /**
     * Подтверждение создания.
     */
    record Confirm() implements PromoCreateEvent {
    }

    /**
     * Возврат на предыдущий шаг.
     */
    record Back() implements PromoCreateEvent {
    }

    /**
     * Отмена мастера.
     */
    record Cancel() implements PromoCreateEvent {
    }
}
