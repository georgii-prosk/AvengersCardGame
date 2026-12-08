package com.avengers.cardgame.command.commands.battle;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.fakes.FakeBattleService;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BattleRound;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.dto.BattleReport;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Тесты для {@link BattleCommand}.
 */
class BattleCommandTest {

    private static final long USER_ID = 1L;
    private static final long OPPONENT_ID = 2L;
    private static final long CHAT_ID = 100L;
    private static final Hero ATTACKER = new Hero(
            1L, "Attacker", HeroRarity.COMMON, 10, 10, 10, "");
    private static final Hero DEFENDER = new Hero(
            2L, "Defender", HeroRarity.COMMON, 5, 5, 5, "");

    private final CallbackCodec codec = new CallbackCodec();
    private final BotLevelConfig botLevel = new BotLevelConfig(
            "Bot", HeroRarity.COMMON, HeroRarity.COMMON, 15, 0);
    private FakeBattleService battleService;
    private BattleCommand command;

    @BeforeEach
    void setUp() {
        battleService = new FakeBattleService(USER_ID);
        battleService.pvpReport = pvpReport();
        battleService.botReport = botReport();
        command = new BattleCommand(
                battleService,
                List.of(botLevel),
                new BattleRenderer("💎"),
                "💎",
                5,
                () -> "token",
                codec,
                new CommandMessages());
    }

    @Test
    @DisplayName("Показывает главное меню боёв")
    void startsWithMenu() throws Exception {
        CommandStart start = command.start(context(), List.of());

        Assertions.assertTrue(start.activeCommand().isPresent());
        String text = message(start.effects());
        Assertions.assertTrue(text.contains("Арена"));
        Assertions.assertTrue(text.contains("Твой рейтинг: 1000"));
        Assertions.assertNotNull(findCallback(start.effects(), "random"));
        Assertions.assertNotNull(findCallback(start.effects(), "opponents"));
        Assertions.assertNotNull(findCallback(start.effects(), "bot_levels"));
    }

    @Test
    @DisplayName("Проводит случайный PvP-бой")
    void battlesRandomOpponent() throws Exception {
        CommandStart start = command.start(context(), List.of());

        CommandOutcome outcome = handle(start, findCallback(start.effects(), "random"));

        Assertions.assertEquals(1, battleService.randomBattles);
        Assertions.assertTrue(message(outcome.effects()).contains("PvP-бой"));
        Assertions.assertTrue(message(outcome.effects()).contains("Победа"));
        Assertions.assertTrue(message(outcome.effects()).contains("+100"));
    }

    @Test
    @DisplayName("Показывает соперников и проводит бой с выбранным")
    void battlesChosenOpponent() throws Exception {
        battleService.opponents = List.of(new BattleOpponent(OPPONENT_ID, "Enemy", 1200));
        CommandStart start = command.start(context(), List.of());

        CommandOutcome opponents = handle(
                start, findCallback(start.effects(), "opponents"));
        Assertions.assertTrue(message(opponents.effects()).contains("Enemy"));

        CommandOutcome outcome = handle(
                opponents, findCallback(opponents.effects(), "opponent"));

        Assertions.assertEquals(OPPONENT_ID, battleService.foughtOpponentId);
        Assertions.assertTrue(message(outcome.effects()).contains("PvP-бой"));
    }

    @Test
    @DisplayName("Показывает условия и проводит бой с ботом")
    void battlesBot() throws Exception {
        CommandStart start = command.start(context(), List.of());

        CommandOutcome levels = handle(
                start, findCallback(start.effects(), "bot_levels"));
        Assertions.assertTrue(message(levels.effects()).contains("Выбери уровень бота"));

        CommandOutcome preview = handle(
                levels, findCallback(levels.effects(), "bot"));
        Assertions.assertTrue(message(preview.effects()).contains("Награда за победу"));

        CommandOutcome outcome = handle(
                preview, findCallback(preview.effects(), "confirm_bot"));

        Assertions.assertEquals(botLevel, battleService.foughtBotLevel);
        Assertions.assertTrue(message(outcome.effects()).contains("Бой с ботом"));
        Assertions.assertTrue(message(outcome.effects()).contains("+15"));
    }

    @Test
    @DisplayName("Повторно показывает условия, если лимит изменился")
    void reconfirmsChangedBotConditions() throws Exception {
        CommandStart start = command.start(context(), List.of());
        CommandOutcome levels = handle(
                start, findCallback(start.effects(), "bot_levels"));
        CommandOutcome preview = handle(
                levels, findCallback(levels.effects(), "bot"));

        battleService.state = new PlayerBattleState(
                USER_ID, 1000, 0, 0, LocalDate.of(2026, 1, 1), 0, 1);
        CommandOutcome updated = handle(
                preview, findCallback(preview.effects(), "confirm_bot"));

        Assertions.assertNull(battleService.foughtBotLevel);
        Assertions.assertTrue(message(updated.effects())
                .contains("Награждённых побед сегодня: 1"));
    }

    @Test
    @DisplayName("Возвращается из выбора бота в меню")
    void returnsToMenu() throws Exception {
        CommandStart start = command.start(context(), List.of());
        CommandOutcome levels = handle(
                start, findCallback(start.effects(), "bot_levels"));

        CommandOutcome outcome = handle(
                levels, findCallback(levels.effects(), "back"));

        Assertions.assertTrue(message(outcome.effects()).contains("Арена"));
    }

    private CommandOutcome handle(CommandStart start, String callbackData) throws Exception {
        return start.activeCommand().orElseThrow().handle(
                context(), callbackInput(callbackData));
    }

    private CommandOutcome handle(CommandOutcome outcome, String callbackData) throws Exception {
        return outcome.next().orElseThrow().handle(
                context(), callbackInput(callbackData));
    }

    private String findCallback(List<Outgoing> effects, String action) {
        return effects.stream()
                .flatMap(outgoing -> outgoing.message().buttons().stream())
                .flatMap(List::stream)
                .map(Button::callbackData)
                .filter(Objects::nonNull)
                .filter(data -> codec.decode(data)
                        .map(callback -> action.equals(callback.action()))
                        .orElse(false))
                .findFirst()
                .orElseThrow();
    }

    private UserInput callbackInput(String data) {
        CallbackData callback = codec.decode(data).orElseThrow();
        return new UserInput(UserInput.Source.CALLBACK, data, Optional.of(callback));
    }

    private CommandContext context() {
        return new CommandContext(USER_ID, CHAT_ID, "Player");
    }

    private String message(List<Outgoing> effects) {
        return effects.getFirst().message().text();
    }

    private BattleReport pvpReport() {
        return new BattleReport(
                true,
                new BattleOpponent(OPPONENT_ID, "Enemy", 1000),
                result(),
                true,
                new BattleRewards(100, 25, false),
                BattleRewards.none(),
                1,
                10);
    }

    private BattleReport botReport() {
        return new BattleReport(
                false,
                new BattleOpponent(0, botLevel.name(), 0),
                result(),
                true,
                new BattleRewards(15, 0, false),
                BattleRewards.none(),
                1,
                5);
    }

    private BattleResult result() {
        return new BattleResult(List.of(
                new BattleRound(1, ATTACKER, DEFENDER, BattleSide.ATTACKER),
                new BattleRound(2, ATTACKER, DEFENDER, BattleSide.ATTACKER),
                new BattleRound(3, ATTACKER, DEFENDER, BattleSide.DEFENDER)));
    }
}
