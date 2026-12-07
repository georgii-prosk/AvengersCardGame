package com.avengers.cardgame.command.commands.promo.admin;

/**
 * Состояния мастера создания промокода.
 */
public enum PromoCreateState {
    AWAIT_CODE,
    AWAIT_LIMIT,
    AWAIT_EXPIRY,
    AWAIT_REWARD,
    CONFIRM
}
