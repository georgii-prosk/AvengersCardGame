package com.avengers.cardgame.bot;

import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.dialog.DialogService;
import com.avengers.cardgame.exception.BotException;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.DefaultLongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Telegram-адаптер: передаёт сообщения и callback-данные общему обработчику команд.
 */
public final class TelegramBot extends DefaultLongPollingUpdateConsumer implements Bot {
    /** Логгер. */
    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    /** Максимальное количество попыток отправки сообщения. */
    private static final int MAX_SEND_ATTEMPTS = 3;
    /** Базовая задержка перед повторной отправкой в миллисекундах. */
    private static final long RETRY_DELAY_MILLIS = 500;

    /** Клиент для работы с Telegram API. */
    private final TelegramClient telegramClient;
    /** Обработчик диалогов. */
    private final DialogService dialogService;

    /**
     * @param token токен бота
     * @param dialogService обработчик диалогов
     */
    public TelegramBot(String token, DialogService dialogService) {
        this.telegramClient = new OkHttpTelegramClient(token);
        this.dialogService = dialogService;
    }

    @Override
    public void sendMessage(@NotNull Message message, long chatId) {
        SendMessage.SendMessageBuilder<?, ?> builder = SendMessage.builder().chatId(chatId).text(message.text());
        if (!message.buttons().isEmpty()) builder.replyMarkup(toKeyboard(message.buttons()));
        SendMessage request = builder.build();

        executeWithRetry(() -> telegramClient.execute(request), chatId);
    }

    @Override
    public void consume(Update update) {
        try {
            if (update.hasCallbackQuery()) {
                handleCallback(update.getCallbackQuery());
                return;
            }
            if (!update.hasMessage() || !update.getMessage().hasText()) return;

            long chatId = update.getMessage().getChatId();
            long userId = update.getMessage().getFrom().getId();
            String userName = update.getMessage().getFrom().getUserName();

            List<Outgoing> effects = dialogService.handle(
                    userId, chatId, userName,
                    new UserInput(UserInput.Source.MESSAGE, update.getMessage().getText()));
            send(effects);
        } catch (Exception exception) {
            log.error("Unexpected error while consuming update", exception);
        }
    }

    /**
     * Обрабатывает нажатие на inline-кнопку.
     * Callback-данные передаются в общий обработчик диалогов.
     */
    private void handleCallback(CallbackQuery query) {
        acknowledgeCallbackQuery(query.getId());
        if (query.getMessage() == null || query.getData() == null) return;

        List<Outgoing> effects = dialogService.handle(
                query.getFrom().getId(),
                query.getMessage().getChatId(),
                query.getFrom().getUserName(),
                new UserInput(UserInput.Source.CALLBACK, query.getData()));
        send(effects);
    }

    private void send(List<Outgoing> effects) {
        for (Outgoing outgoing : effects) {
            try {
                sendMessage(outgoing.message(), outgoing.chatId());
            } catch (RuntimeException exception) {
                log.error("Failed to send outgoing message to chat {}", outgoing.chatId(), exception);
            }
        }
    }

    /**
     * Убирает индикатор загрузки с нажатой кнопки.
     */
    private void acknowledgeCallbackQuery(String callbackQueryId) {
        try {
            telegramClient.execute(AnswerCallbackQuery.builder().callbackQueryId(callbackQueryId).build());
        } catch (TelegramApiException exception) {
            log.error("Failed to answer callback query", exception);
        }
    }

    /**
     * Конвертирует внутреннее представление кнопок в формат Telegram API.
     */
    private InlineKeyboardMarkup toKeyboard(List<List<Button>> rows) {
        List<InlineKeyboardRow> keyboard = new ArrayList<>();
        for (List<Button> row : rows) {
            InlineKeyboardRow keyboardRow = new InlineKeyboardRow();
            for (Button button : row) {
                keyboardRow.add(InlineKeyboardButton.builder().text(button.text())
                        .callbackData(button.callbackData()).build());
            }
            keyboard.add(keyboardRow);
        }
        return InlineKeyboardMarkup.builder().keyboard(keyboard).build();
    }

    /**
     * Выполняет переданное действие с механизмом повторных попыток (retry).
     *
     * @param action действие для выполнения
     * @param chatId идентификатор чата (для логирования)
     */
    private void executeWithRetry(TelegramAction action, long chatId) {
        for (int attempt = 1; ; attempt++) {
            try {
                action.execute();
                return;
            } catch (TelegramApiException exception) {
                if (attempt >= MAX_SEND_ATTEMPTS) {
                    log.error("Failed to send message to chat {} after {} attempts", chatId, MAX_SEND_ATTEMPTS, exception);
                    throw new BotException("Failed to send message to chat " + chatId, exception);
                }
                log.warn("Failed to send message to chat {}. Attempt {}/{}", chatId, attempt, MAX_SEND_ATTEMPTS, exception);
                try {
                    long delay = RETRY_DELAY_MILLIS * (1L << (attempt - 1));
                    TimeUnit.MILLISECONDS.sleep(delay);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new BotException("Interrupted while waiting to retry message sending", interrupted);
                }
            }
        }
    }

    /**
     * Функциональный интерфейс для действий, которые могут выбросить TelegramApiException.
     */
    @FunctionalInterface
    private interface TelegramAction {
        void execute() throws TelegramApiException;
    }
}