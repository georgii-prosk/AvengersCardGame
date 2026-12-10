package com.avengers.cardgame.bot;

import com.avengers.cardgame.messaging.Message;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Отправляет сообщение через всех подключённых ботов.
 * <p>
 * Ошибка одного мессенджера не мешает доставке через остальные
 */
public final class CompositeBot implements Bot {

    /** Логгер. */
    private static final Logger log = LoggerFactory.getLogger(CompositeBot.class);

    /** Боты-получатели. */
    private final List<Bot> delegates;

    /**
     * @param delegates подключённые боты
     */
    public CompositeBot(@NotNull List<Bot> delegates) {
        this.delegates = List.copyOf(delegates);
    }

    @Override
    public void sendMessage(@NotNull Message message, long chatId) {
        for (Bot delegate : delegates) {
            try {
                delegate.sendMessage(message, chatId);
            } catch (RuntimeException exception) {
                log.debug("{} failed to deliver message to chat {}",
                        delegate.getClass().getSimpleName(), chatId, exception);
            }
        }
    }
}
