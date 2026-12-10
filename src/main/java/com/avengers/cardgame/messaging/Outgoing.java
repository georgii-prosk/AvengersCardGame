package com.avengers.cardgame.messaging;

import java.util.Objects;

/**
 * Исходящее сообщение с явным получателем.
 * <p>
 * Используется вместо прямой отправки через бота: сначала состояние сценария
 * обновляется, затем внешний слой отправляет накопленные сообщения.
 *
 * @param chatId  идентификатор чата получателя
 * @param message сообщение
 */
public record Outgoing(long chatId, Message message) {

    public Outgoing {
        Objects.requireNonNull(message, "Message must not be null");
    }
}
