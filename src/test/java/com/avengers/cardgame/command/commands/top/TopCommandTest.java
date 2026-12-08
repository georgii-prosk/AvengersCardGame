package com.avengers.cardgame.command.commands.top;

import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.fakes.FakeBattleService;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.presentation.BattleRenderer;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Тесты для {@link TopCommand}.
 */
class TopCommandTest {

    private static final long USER_ID = 1L;
    private static final long CHAT_ID = 100L;

    @Test
    @DisplayName("Показывает топ и место игрока")
    void showsTopAndPlace() {
        FakeBattleService battleService = new FakeBattleService(USER_ID);
        battleService.top = List.of(
                new TopPlayer(1, 2L, "Leader", 1300),
                new TopPlayer(2, USER_ID, "Player", 1000));
        battleService.place = new TopPlayer(2, USER_ID, "Player", 1000);
        TopCommand command = new TopCommand(
                battleService, new BattleRenderer("💎"), 10);

        CommandStart start = command.start(context(), List.of());

        String text = start.effects().getFirst().message().text();
        Assertions.assertTrue(text.contains("Топ игроков"));
        Assertions.assertTrue(text.contains("Leader — 1300"));
        Assertions.assertTrue(text.contains("Твоё место: #2"));
    }

    @Test
    @DisplayName("Сообщает, если пользователь не найден")
    void reportsUnknownUser() {
        FakeBattleService battleService = new FakeBattleService(USER_ID);
        TopCommand command = new TopCommand(
                battleService, new BattleRenderer("💎"), 10);

        CommandStart start = command.start(context(), List.of());

        Assertions.assertEquals(
                "Пользователь не найден. Начните с /start.",
                start.effects().getFirst().message().text());
    }

    private CommandContext context() {
        return new CommandContext(USER_ID, CHAT_ID, "Player");
    }
}
