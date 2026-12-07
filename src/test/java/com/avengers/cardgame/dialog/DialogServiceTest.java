package com.avengers.cardgame.dialog;

import com.avengers.cardgame.command.ActiveCommand;
import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandRegistry;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Тесты корневого автомата диалога.
 */
class DialogServiceTest {

    private static final long USER_ID = 1L;
    private static final long CHAT_ID = 10L;

    private final CallbackCodec codec = new CallbackCodec();
    private final CommandMessages messages = new CommandMessages();
    private final DialogService service = new DialogService(
            new CommandRegistry(List.of(new TestCommand())),
            new InMemoryDialogSessionStore(),
            codec,
            messages,
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
            Duration.ofMinutes(30)
    );

    @Test
    @DisplayName("Команда запускается, данные обрабатываются, затем сессия завершается")
    void runsCommandSession() {
        List<Outgoing> prompt = service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.MESSAGE, "/test"));
        assertEquals("prompt", prompt.getFirst().message().text());

        List<Outgoing> success = service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.MESSAGE, "ok"));
        assertEquals("success", success.getFirst().message().text());

        List<Outgoing> unknown = service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.MESSAGE, "ok"));
        assertEquals(messages.unknownCommand(), unknown.getFirst().message().text());
    }

    @Test
    @DisplayName("Callback с правильным токеном попадает в активный сценарий")
    void acceptsCallbackWithValidToken() {
        service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.MESSAGE, "/test"));

        String callback = codec.encode("token", "action");
        List<Outgoing> success = service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.CALLBACK, callback));

        assertEquals("success", success.getFirst().message().text());
    }

    @Test
    @DisplayName("Callback с чужим токеном не попадает в сценарий")
    void rejectsCallbackWithForeignToken() {
        service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.MESSAGE, "/test"));

        String callback = codec.encode("foreign", "action");
        List<Outgoing> expired = service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.CALLBACK, callback));

        assertEquals(messages.sessionExpired(), expired.getFirst().message().text());
    }

    @Test
    @DisplayName("Новая команда отменяет предыдущий сценарий")
    void newCommandCancelsActiveSession() {
        service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.MESSAGE, "/test"));

        List<Outgoing> effects = service.handle(USER_ID, CHAT_ID, "Tony",
                new UserInput(UserInput.Source.MESSAGE, "/test"));

        assertEquals(2, effects.size());
        assertEquals(messages.cancelled(), effects.getFirst().message().text());
        assertEquals("prompt", effects.getLast().message().text());
    }

    private static final class TestCommand implements Command {

        private final CommandName name = new CommandName("/test");

        @Override
        public CommandName name() {
            return name;
        }

        @Override
        public String description() {
            return "тестовая команда.";
        }

        @Override
        public CommandStart start(CommandContext ctx, List<String> args) {
            return new CommandStart(
                    Optional.of(new TestActive(ctx.userId())),
                    List.of(new Outgoing(ctx.chatId(), new Message("prompt"))));
        }
    }

    private static final class TestActive implements ActiveCommand {

        private final long userId;
        private final Clock clock = Clock.fixed(
                Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

        private TestActive(long userId) {
            this.userId = userId;
        }

        @Override
        public String token() {
            return "token";
        }

        @Override
        public long userId() {
            return userId;
        }

        @Override
        public String name() {
            return "/test";
        }

        @Override
        public Instant updatedAt() {
            return clock.instant();
        }

        @Override
        public CommandOutcome handle(CommandContext ctx, UserInput input) {
            return new CommandOutcome(
                    Optional.empty(),
                    List.of(new Outgoing(ctx.chatId(), new Message("success"))));
        }

        @Override
        public CommandOutcome cancel(CommandContext ctx) {
            return new CommandOutcome(
                    Optional.empty(),
                    List.of(new Outgoing(ctx.chatId(), new Message(messages().cancelled()))));
        }

        private CommandMessages messages() {
            return new CommandMessages();
        }
    }
}
