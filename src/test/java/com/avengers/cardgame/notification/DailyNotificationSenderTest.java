package com.avengers.cardgame.notification;

import com.avengers.cardgame.bot.Bot;
import com.avengers.cardgame.messaging.Outgoing;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Тесты для {@link DailyNotificationSender}.
 */
class DailyNotificationSenderTest {

    @Test
    @DisplayName("Отправляет сообщение о доступной ежедневной награде")
    void sendsDailyNotification() {
        List<Outgoing> sent = new ArrayList<>();
        Bot sender = (message, chatId) -> sent.add(new Outgoing(chatId, message));
        DailyNotificationSender notifier = new DailyNotificationSender(sender);

        notifier.notifyDailyAvailable(42L);

        Assertions.assertEquals(1, sent.size());
        Assertions.assertEquals(42L, sent.getFirst().chatId());
        Assertions.assertEquals(
                "🔔 Ежедневная награда снова доступна!",
                sent.getFirst().message().text());
    }
}
