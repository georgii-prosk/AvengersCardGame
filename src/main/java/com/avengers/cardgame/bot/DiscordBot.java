package com.avengers.cardgame.bot;

import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.dialog.DialogService;
import com.avengers.cardgame.exception.BotException;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.ItemComponent;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Discord-адаптер: передаёт сообщения и нажатия кнопок общему обработчику диалогов.
 * <p>
 * Идентификатор чата в Discord — это идентификатор канала. Если канал не найден
 * в кэше, он трактуется как идентификатор пользователя и открывается личный чат
 * (это нужно для уведомлений, которые адресуются по {@code userId}).
 */
public final class DiscordBot extends ListenerAdapter implements Bot {
    /** Логгер. */
    private static final Logger log = LoggerFactory.getLogger(DiscordBot.class);
    /** Максимальное количество попыток отправки сообщения. */
    private static final int MAX_SEND_ATTEMPTS = 3;
    /** Базовая задержка перед повторной отправкой в миллисекундах. */
    private static final long RETRY_DELAY_MILLIS = 500;
    /** Ограничение Discord на длину одного сообщения. */
    private static final int MAX_MESSAGE_LENGTH = 2000;
    /** Ограничение Discord на количество рядов кнопок. */
    private static final int MAX_ACTION_ROWS = 5;
    /** Ограничение Discord на количество кнопок в ряду. */
    private static final int MAX_BUTTONS_PER_ROW = 5;

    /** Токен бота. */
    private final String token;
    /** Обработчик диалогов. */
    private final DialogService dialogService;
    /** Подключённый клиент Discord; {@code null}, пока бот не запущен. */
    private final AtomicReference<JDA> jda = new AtomicReference<>();
    /** Каналы, в которых бот уже получал события. */
    private final Map<Long, MessageChannel> knownChannels = new ConcurrentHashMap<>();

    /**
     * @param token         токен Discord-бота
     * @param dialogService обработчик диалогов
     */
    public DiscordBot(String token, DialogService dialogService) {
        this.token = token;
        this.dialogService = dialogService;
    }

    /**
     * Подключается к Discord и начинает принимать события.
     * <p>
     * Метод не блокирует вызывающий поток: подключение выполняется в фоновых
     * потоках JDA. Требуется включённый privileged intent «Message Content»
     * в настройках приложения Discord.
     */
    public void start() {
        JDA client = JDABuilder.createDefault(
                        token,
                        GatewayIntent.GUILD_MESSAGES,
                        GatewayIntent.DIRECT_MESSAGES,
                        GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(this)
                .build();
        jda.set(client);
        log.info("Discord bot is connecting");
    }

    /**
     * Отключает бота от Discord.
     */
    public void stop() {
        JDA client = jda.getAndSet(null);
        knownChannels.clear();
        if (client != null) {
            client.shutdown();
        }
    }

    @Override
    public void sendMessage(@NotNull Message message, long chatId) {
        JDA client = requireClient();
        MessageChannel channel = resolveChannel(client, chatId);

        List<String> parts = split(message.text());
        if (parts.isEmpty()) {
            if (message.buttons().isEmpty()) {
                return;
            }
            parts = List.of("");
        }

        for (int index = 0; index < parts.size(); index++) {
            boolean last = index == parts.size() - 1;
            MessageCreateBuilder builder = new MessageCreateBuilder();
            String part = parts.get(index);
            if (!part.isBlank()) {
                builder.setContent(part);
            }
            if (last) {
                List<ActionRow> rows = toActionRows(message.buttons());
                if (!rows.isEmpty()) {
                    builder.addComponents(rows);
                }
            }

            MessageCreateData request = builder.build();
            executeWithRetry(() -> channel.sendMessage(request).complete(), chatId);
        }
    }

    @Override
    public void onReady(ReadyEvent event) {
        log.info("Discord bot started as {}", event.getJDA().getSelfUser().getName());
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        try {
            if (event.getAuthor().isBot()) {
                return;
            }

            knownChannels.put(event.getChannel().getIdLong(), event.getChannel());
            List<Outgoing> effects = dialogService.handle(
                    event.getAuthor().getIdLong(),
                    event.getChannel().getIdLong(),
                    event.getAuthor().getEffectiveName(),
                    new UserInput(UserInput.Source.MESSAGE,
                            normalizeCommand(event.getMessage().getContentRaw())));
            send(effects);
        } catch (Exception exception) {
            log.error("Unexpected error while consuming Discord message", exception);
        }
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        acknowledgeInteraction(event);
        try {
            MessageChannel channel = (MessageChannel) event.getChannel();
            knownChannels.put(channel.getIdLong(), channel);
            List<Outgoing> effects = dialogService.handle(
                    event.getUser().getIdLong(),
                    event.getChannel().getIdLong(),
                    event.getUser().getEffectiveName(),
                    new UserInput(UserInput.Source.CALLBACK, event.getComponentId()));
            send(effects);
        } catch (Exception exception) {
            log.error("Unexpected error while consuming Discord button interaction", exception);
        }
    }

    /**
     * Discord не позволяет отправлять обычные сообщения, начинающиеся с «/»:
     * такой ввод перехватывает клиент slash-команд. Поэтому в Discord команды
     * можно писать через «!» — префикс заменяется на «/» перед обработкой.
     *
     * @param content исходный текст сообщения
     * @return текст с префиксом «/», если использовался «!»
     */
    private String normalizeCommand(String content) {
        if (content.length() > 1 && content.charAt(0) == '!'
                && !Character.isWhitespace(content.charAt(1))) {
            return "/" + content.substring(1);
        }
        return content;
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
     * Подтверждает взаимодействие, чтобы Discord не показывал ошибку нажатия.
     */
    private void acknowledgeInteraction(ButtonInteractionEvent event) {
        event.deferEdit().queue(
                null,
                error -> log.error("Failed to acknowledge Discord button interaction", error));
    }

    /**
     * Находит канал по идентификатору.
     * <p>
     * Если канал не закэширован, идентификатор считается идентификатором
     * пользователя, и с ним открывается личный чат.
     */
    private MessageChannel resolveChannel(JDA client, long chatId) {
        MessageChannel channel = knownChannels.get(chatId);
        if (channel == null) {
            channel = client.getChannelById(MessageChannel.class, chatId);
        }
        if (channel == null) {
            channel = client.getPrivateChannelById(chatId);
        }
        if (channel == null) {
            try {
                channel = client.openPrivateChannelById(chatId).complete();
            } catch (RuntimeException exception) {
                throw new BotException("Cannot resolve Discord channel " + chatId, exception);
            }
        }
        knownChannels.put(chatId, channel);
        return channel;
    }

    private JDA requireClient() {
        JDA client = jda.get();
        if (client == null) {
            throw new BotException("Discord bot is not started", new IllegalStateException("JDA is null"));
        }
        return client;
    }

    /**
     * Конвертирует внутреннее представление кнопок в ряды компонентов Discord.
     * <p>
     * Discord ограничивает сообщение пятью рядами по пять кнопок. Кнопки без
     * callback-данных пропускаются: они не могут инициировать действие.
     */
    private List<ActionRow> toActionRows(List<List<Button>> rows) {
        List<ActionRow> result = new ArrayList<>();
        for (List<Button> row : rows) {
            if (result.size() >= MAX_ACTION_ROWS) {
                break;
            }
            List<ItemComponent> components = new ArrayList<>();
            for (Button button : row) {
                if (components.size() >= MAX_BUTTONS_PER_ROW) {
                    break;
                }
                net.dv8tion.jda.api.interactions.components.buttons.Button discordButton =
                        toDiscordButton(button);
                if (discordButton != null) {
                    components.add(discordButton);
                }
            }
            if (!components.isEmpty()) {
                result.add(ActionRow.of(components));
            }
        }
        return result;
    }

    private net.dv8tion.jda.api.interactions.components.buttons.Button toDiscordButton(
            Button button) {
        String callbackData = button.callbackData();
        if (callbackData == null || callbackData.isEmpty()) {
            log.warn("Skipping Discord button without callback data: {}", button.text());
            return null;
        }
        if (callbackData.length()
                > net.dv8tion.jda.api.interactions.components.buttons.Button.ID_MAX_LENGTH) {
            log.warn("Skipping Discord button with too long callback data: {}", button.text());
            return null;
        }
        String label = truncate(button.text(),
                net.dv8tion.jda.api.interactions.components.buttons.Button.LABEL_MAX_LENGTH);
        return net.dv8tion.jda.api.interactions.components.buttons.Button.secondary(
                callbackData, label);
    }

    /**
     * Разбивает текст на части, помещающиеся в лимит Discord.
     * Предпочитает разрывать сообщение по переводу строки.
     */
    private List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return parts;
        }
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + MAX_MESSAGE_LENGTH, text.length());
            if (end < text.length()) {
                int newline = text.lastIndexOf('\n', end);
                if (newline > start) {
                    end = newline + 1;
                }
            }
            // Не разрываем суррогатную пару эмодзи.
            if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) {
                end--;
            }
            parts.add(text.substring(start, end));
            start = end;
        }
        return parts;
    }

    private String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        int end = maxLength;
        if (Character.isHighSurrogate(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(0, end);
    }

    /**
     * Выполняет переданное действие с механизмом повторных попыток (retry).
     *
     * @param action действие для выполнения
     * @param chatId идентификатор чата (для логирования)
     */
    private void executeWithRetry(Runnable action, long chatId) {
        for (int attempt = 1; ; attempt++) {
            try {
                action.run();
                return;
            } catch (RuntimeException exception) {
                boolean retryable = !(exception instanceof ErrorResponseException error)
                        || error.isServerError();
                if (attempt >= MAX_SEND_ATTEMPTS || !retryable) {
                    log.error("Failed to send message to chat {} after {} attempts",
                            chatId, attempt, exception);
                    throw new BotException("Failed to send message to chat " + chatId, exception);
                }
                log.warn("Failed to send message to chat {}. Attempt {}/{}",
                        chatId, attempt, MAX_SEND_ATTEMPTS, exception);
                try {
                    long delay = RETRY_DELAY_MILLIS * (1L << (attempt - 1));
                    TimeUnit.MILLISECONDS.sleep(delay);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new BotException(
                            "Interrupted while waiting to retry message sending", interrupted);
                }
            }
        }
    }
}
