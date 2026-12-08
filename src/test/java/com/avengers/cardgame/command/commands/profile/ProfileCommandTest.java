package com.avengers.cardgame.command.commands.profile;

import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.fakes.FakeBattleService;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.service.UserService;
import com.avengers.cardgame.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Тесты для {@link ProfileCommand}.
 */
class ProfileCommandTest {

    private static final long USER_ID = 1L;
    private static final long CHAT_ID = 100L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    @Test
    @DisplayName("Показывает рейтинг, победы и поражения")
    void showsBattleStats() throws Exception {
        InMemoryUserRepository users = new InMemoryUserRepository();
        users.save(TestUser.of(
                USER_ID, PlayerName.of("Player"), null, 50, 10, 3, NOW, NOW));
        UserService userService = new UserServiceImpl(users);
        FakeBattleService battleService = new FakeBattleService(USER_ID);
        battleService.state = new PlayerBattleState(
                USER_ID, 1030, 3, 2, LocalDate.of(2026, 1, 1), 0, 0);
        ProfileCommand command = new ProfileCommand(userService, battleService);

        CommandStart start = command.start(
                new CommandContext(USER_ID, CHAT_ID, "Player"), List.of());

        String text = start.effects().getFirst().message().text();
        Assertions.assertTrue(text.contains("Рейтинг: 1030"));
        Assertions.assertTrue(text.contains("Победы: 3 | Поражения: 2"));
    }
}
