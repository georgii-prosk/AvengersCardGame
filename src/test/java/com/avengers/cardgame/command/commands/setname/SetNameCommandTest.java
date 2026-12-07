package com.avengers.cardgame.command.commands.setname;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.service.UserService;
import com.avengers.cardgame.service.impl.UserServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тест вертикального среза /setname.
 */
class SetNameCommandTest {

    private static final long USER_ID = 1L;
    private static final long CHAT_ID = 10L;

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
    private final TokenGenerator tokens = () -> "token123";
    private final CallbackCodec codec = new CallbackCodec();
    private final CommandMessages messages = new CommandMessages();

    private UserService userService() throws Exception {
        UserService service = new UserServiceImpl(new InMemoryUserRepository());
        service.registerIfAbsent(USER_ID, PlayerName.of("OldName"));
        return service;
    }

    private CommandContext context() {
        return new CommandContext(USER_ID, CHAT_ID, "Tony");
    }

    @Test
    @DisplayName("Команда просит имя, а затем обновляет его отдельным сообщением")
    void updatesNameAfterSeparateMessage() throws Exception {
        UserService users = userService();
        SetNameCommand command = new SetNameCommand(users, tokens, codec, clock, messages);

        CommandStart start = command.start(context(), List.of());
        assertEquals("✏️ Введите новое имя (до 128 символов, латиница).",
                start.effects().getFirst().message().text());

        CommandOutcome outcome = start.activeCommand().orElseThrow()
                .handle(context(), new UserInput(UserInput.Source.MESSAGE, "NewName"));

        assertTrue(outcome.next().isEmpty());
        assertEquals("Вы сменили отображаемое имя на NewName",
                outcome.effects().getFirst().message().text());
        assertEquals("NewName", users.getByUserId(USER_ID).playerName().value());
    }

    @Test
    @DisplayName("Невалидное имя оставляет сценарий активным")
    void keepsSessionOnInvalidName() throws Exception {
        UserService users = userService();
        SetNameCommand command = new SetNameCommand(users, tokens, codec, clock, messages);

        CommandStart start = command.start(context(), List.of());
        CommandOutcome outcome = start.activeCommand().orElseThrow()
                .handle(context(), new UserInput(UserInput.Source.MESSAGE, "Bad Name"));

        assertTrue(outcome.next().isPresent());
        assertEquals(2, outcome.effects().size());
        assertEquals("OldName", users.getByUserId(USER_ID).playerName().value());
    }
}
