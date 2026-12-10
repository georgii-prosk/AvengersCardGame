package com.avengers.cardgame.bot;

import com.avengers.cardgame.exception.BotException;
import com.avengers.cardgame.messaging.Message;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Тесты для {@link CompositeBot}.
 */
class CompositeBotTest {

    /**
     * Бот, запоминающий получателей и умеющий имитировать сбой.
     */
    private static final class RecordingBot implements Bot {
        private final List<Long> chatIds = new ArrayList<>();
        private final boolean failing;

        private RecordingBot(boolean failing) {
            this.failing = failing;
        }

        @Override
        public void sendMessage(Message message, long chatId) {
            if (failing) {
                throw new BotException("Delivery failed", new IllegalStateException());
            }
            chatIds.add(chatId);
        }
    }

    @Test
    @DisplayName("Отправляет сообщение через всех ботов")
    void sendsThroughAllBots() {
        RecordingBot first = new RecordingBot(false);
        RecordingBot second = new RecordingBot(false);
        CompositeBot bot = new CompositeBot(List.of(first, second));

        bot.sendMessage(new Message("hello"), 42L);

        Assertions.assertEquals(List.of(42L), first.chatIds);
        Assertions.assertEquals(List.of(42L), second.chatIds);
    }

    @Test
    @DisplayName("Сбой одного бота не мешает остальным")
    void failureDoesNotStopOtherBots() {
        RecordingBot failing = new RecordingBot(true);
        RecordingBot working = new RecordingBot(false);
        CompositeBot bot = new CompositeBot(List.of(failing, working));

        bot.sendMessage(new Message("hello"), 42L);

        Assertions.assertEquals(List.of(42L), working.chatIds);
    }
}
