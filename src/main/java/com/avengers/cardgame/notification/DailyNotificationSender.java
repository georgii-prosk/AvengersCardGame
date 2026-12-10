package com.avengers.cardgame.notification;

import com.avengers.cardgame.bot.Bot;
import com.avengers.cardgame.messaging.Message;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Отправляет уведомление о доступности ежедневной награды.
 */
public final class DailyNotificationSender implements DailyNotifier {

    private static final String NOTIFICATION_MESSAGE =
            "🔔 Ежедневная награда снова доступна!";

    private final Bot sender;

    /**
     * @param sender отправитель сообщений
     */
    public DailyNotificationSender(@NotNull Bot sender) {
        this.sender = Objects.requireNonNull(sender, "Message sender must not be null");
    }

    @Override
    public void notifyDailyAvailable(long userId) {
        sender.sendMessage(new Message(NOTIFICATION_MESSAGE), userId);
    }
}
