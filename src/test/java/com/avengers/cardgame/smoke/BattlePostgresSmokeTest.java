package com.avengers.cardgame.smoke;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRegistry;
import com.avengers.cardgame.command.RandomTokenGenerator;
import com.avengers.cardgame.command.RegisteringCommand;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.command.commands.battle.BattleCommand;
import com.avengers.cardgame.command.commands.cancel.CancelCommand;
import com.avengers.cardgame.command.commands.deck.DeckCommand;
import com.avengers.cardgame.command.commands.top.TopCommand;
import com.avengers.cardgame.config.BattleConfig;
import com.avengers.cardgame.config.ConnectionFactory;
import com.avengers.cardgame.config.DatabaseConfig;
import com.avengers.cardgame.config.DatabaseMigrator;
import com.avengers.cardgame.dialog.DialogService;
import com.avengers.cardgame.dialog.InMemoryDialogSessionStore;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.fakes.ScriptedRandom;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.bot.Bot;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.notification.BattleNotificationSender;
import com.avengers.cardgame.notification.BattleNotifier;
import com.avengers.cardgame.model.BattleHistoryEntry;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.repository.BattleHistoryRepository;
import com.avengers.cardgame.repository.UserRepository;
import com.avengers.cardgame.repository.impl.PostgresBattleHistoryRepository;
import com.avengers.cardgame.repository.impl.PostgresBattleRepository;
import com.avengers.cardgame.repository.impl.PostgresDeckRepository;
import com.avengers.cardgame.repository.impl.PostgresUserCardRepository;
import com.avengers.cardgame.repository.impl.PostgresUserRepository;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.DeckService;
import com.avengers.cardgame.service.HeroService;
import com.avengers.cardgame.service.UserService;
import com.avengers.cardgame.service.impl.BattleDayProvider;
import com.avengers.cardgame.service.impl.BattleDeckLoader;
import com.avengers.cardgame.service.impl.BattleEngineImpl;
import com.avengers.cardgame.service.impl.BattleGuard;
import com.avengers.cardgame.service.impl.BattleReportFactory;
import com.avengers.cardgame.service.impl.BattleRewardsPolicyImpl;
import com.avengers.cardgame.service.impl.BattleServiceImpl;
import com.avengers.cardgame.service.impl.BotDeckFactory;
import com.avengers.cardgame.service.impl.DeckServiceImpl;
import com.avengers.cardgame.service.impl.HeroServiceImpl;
import com.avengers.cardgame.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Ручной smoke-тест боёв на реальной PostgreSQL.
 * <p>
 * Запускается только при {@code RUN_BATTLE_SMOKE=true}; обычный {@code mvn test}
 * его пропускает. База должна быть отдельной от рабочей.
 */
class BattlePostgresSmokeTest {

    private static final String RUN_FLAG = "RUN_BATTLE_SMOKE";
    private static final LocalDate BATTLE_DAY = LocalDate.of(2026, 1, 1);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private ConnectionFactory connectionFactory;
    private UserRepository userRepository;
    private PostgresBattleRepository battleRepository;

    @BeforeEach
    void setUp() {
        Assumptions.assumeTrue(Boolean.parseBoolean(System.getenv(RUN_FLAG)),
                "Set RUN_BATTLE_SMOKE=true to run the PostgreSQL smoke test");

        DatabaseConfig databaseConfig = databaseConfig();
        new DatabaseMigrator(databaseConfig).migrate();

        connectionFactory = new ConnectionFactory(databaseConfig);
        userRepository = new PostgresUserRepository(connectionFactory);
        battleRepository = new PostgresBattleRepository(connectionFactory);
    }

    @Test
    @DisplayName("Возвращает состояние по умолчанию и сбрасывает счётчики другого дня")
    void returnsStateAndResetsDailyCounters() throws Exception {
        long userId = uniqueUserId();
        userRepository.save(userObject(userId, "State"));
        try {
            PlayerBattleState fresh = battleRepository.getState(userId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1000, fresh.rating());
            Assertions.assertEquals(0, fresh.attacksToday());
            Assertions.assertEquals(0, fresh.botWinsToday());
            Assertions.assertEquals(BATTLE_DAY, fresh.battleDay());

            saveState(userId, 1200, 3, 1, BATTLE_DAY, 4, 2);

            PlayerBattleState sameDay = battleRepository.getState(userId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1200, sameDay.rating());
            Assertions.assertEquals(3, sameDay.wins());
            Assertions.assertEquals(1, sameDay.losses());
            Assertions.assertEquals(4, sameDay.attacksToday());
            Assertions.assertEquals(2, sameDay.botWinsToday());

            PlayerBattleState nextDay = battleRepository.getState(
                    userId, 1000, BATTLE_DAY.plusDays(1));
            Assertions.assertEquals(1200, nextDay.rating());
            Assertions.assertEquals(3, nextDay.wins());
            Assertions.assertEquals(1, nextDay.losses());
            Assertions.assertEquals(0, nextDay.attacksToday());
            Assertions.assertEquals(0, nextDay.botWinsToday());
            Assertions.assertEquals(BATTLE_DAY.plusDays(1), nextDay.battleDay());
        } finally {
            cleanup(userId);
        }
    }

    @Test
    @DisplayName("Применяет PvP-итог: балансы, рейтинг, статистику и лимиты")
    void appliesPvpSettlement() throws Exception {
        long attackerId = uniqueUserId();
        long defenderId = uniqueUserId();
        userRepository.save(userObject(attackerId, "Attacker"));
        userRepository.save(userObject(defenderId, "Defender"));
        try {
            battleRepository.apply(new PvpSettlement(
                    attackerId,
                    defenderId,
                    true,
                    new BattleRewards(100, 25, false),
                    BattleRewards.none(),
                    BATTLE_DAY,
                    1000));

            Assertions.assertEquals(100, balance(attackerId));
            Assertions.assertEquals(0, balance(defenderId));
            PlayerBattleState attacker = battleRepository.getState(
                    attackerId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1025, attacker.rating());
            Assertions.assertEquals(1, attacker.wins());
            Assertions.assertEquals(0, attacker.losses());
            Assertions.assertEquals(1, attacker.attacksToday());
            PlayerBattleState defender = battleRepository.getState(
                    defenderId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1000, defender.rating());
            Assertions.assertEquals(0, defender.wins());
            Assertions.assertEquals(1, defender.losses());
            Assertions.assertEquals(0, defender.attacksToday());

            battleRepository.apply(new PvpSettlement(
                    attackerId,
                    defenderId,
                    false,
                    new BattleRewards(20, -15, false),
                    new BattleRewards(30, 10, false),
                    BATTLE_DAY,
                    1000));

            Assertions.assertEquals(120, balance(attackerId));
            Assertions.assertEquals(30, balance(defenderId));
            attacker = battleRepository.getState(attackerId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1010, attacker.rating());
            Assertions.assertEquals(1, attacker.wins());
            Assertions.assertEquals(1, attacker.losses());
            Assertions.assertEquals(2, attacker.attacksToday());
            defender = battleRepository.getState(defenderId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1010, defender.rating());
            Assertions.assertEquals(1, defender.wins());
            Assertions.assertEquals(1, defender.losses());
            Assertions.assertEquals(0, defender.attacksToday());

            battleRepository.apply(new PvpSettlement(
                    attackerId,
                    defenderId,
                    true,
                    BattleRewards.none(),
                    BattleRewards.none(),
                    BATTLE_DAY,
                    1000,
                    false));

            attacker = battleRepository.getState(attackerId, 1000, BATTLE_DAY);
            Assertions.assertEquals(2, attacker.attacksToday());
            Assertions.assertEquals(2, attacker.wins());
        } finally {
            cleanup(attackerId, defenderId);
        }
    }

    @Test
    @DisplayName("Сбрасывает суточные счётчики и ограничивает рейтинг снизу нулём")
    void resetsCountersAndClampsRating() throws Exception {
        long attackerId = uniqueUserId();
        long defenderId = uniqueUserId();
        userRepository.save(userObject(attackerId, "Attacker"));
        userRepository.save(userObject(defenderId, "Defender"));
        try {
            saveState(attackerId, 5, 0, 0, BATTLE_DAY.minusDays(1), 9, 4);
            saveState(defenderId, 1000, 0, 0, BATTLE_DAY.minusDays(1), 5, 1);

            battleRepository.apply(new PvpSettlement(
                    attackerId,
                    defenderId,
                    false,
                    new BattleRewards(0, -15, false),
                    new BattleRewards(30, 10, false),
                    BATTLE_DAY,
                    1000));

            PlayerBattleState attacker = battleRepository.getState(
                    attackerId, 1000, BATTLE_DAY);
            Assertions.assertEquals(0, attacker.rating());
            Assertions.assertEquals(1, attacker.attacksToday());
            Assertions.assertEquals(0, attacker.botWinsToday());

            PlayerBattleState defender = battleRepository.getState(
                    defenderId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1010, defender.rating());
            Assertions.assertEquals(0, defender.attacksToday());
            Assertions.assertEquals(0, defender.botWinsToday());
        } finally {
            cleanup(attackerId, defenderId);
        }
    }

    @Test
    @DisplayName("Применяет бой с ботом без изменения рейтинга и статистики PvP")
    void appliesBotSettlement() throws Exception {
        long userId = uniqueUserId();
        userRepository.save(userObject(userId, "BotPlayer"));
        try {
            saveState(userId, 1100, 5, 2, BATTLE_DAY.minusDays(1), 7, 4);

            battleRepository.apply(new BotBattleSettlement(
                    userId, true, new BattleRewards(15, 0, false), BATTLE_DAY, 1000));

            Assertions.assertEquals(15, balance(userId));
            PlayerBattleState state = battleRepository.getState(userId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1100, state.rating());
            Assertions.assertEquals(5, state.wins());
            Assertions.assertEquals(2, state.losses());
            Assertions.assertEquals(0, state.attacksToday());
            Assertions.assertEquals(1, state.botWinsToday());

            battleRepository.apply(new BotBattleSettlement(
                    userId, true, new BattleRewards(0, 0, true), BATTLE_DAY, 1000));
            battleRepository.apply(new BotBattleSettlement(
                    userId, false, new BattleRewards(4, 0, false), BATTLE_DAY, 1000));

            Assertions.assertEquals(19, balance(userId));
            state = battleRepository.getState(userId, 1000, BATTLE_DAY);
            Assertions.assertEquals(1, state.botWinsToday());
        } finally {
            cleanup(userId);
        }
    }

    @Test
    @DisplayName("Находит соперников, топ и место игрока")
    void findsOpponentsTopAndPlace() throws Exception {
        long selfId = uniqueUserId();
        long firstId = uniqueUserId();
        long secondId = uniqueUserId();
        long incompleteId = uniqueUserId();
        userRepository.save(userObject(selfId, "Self"));
        userRepository.save(userObject(firstId, "First"));
        userRepository.save(userObject(secondId, "Second"));
        userRepository.save(userObject(incompleteId, "Incomplete"));
        try {
            saveDeck(firstId, 3);
            saveDeck(secondId, 3);
            saveDeck(incompleteId, 2);
            saveState(firstId, 2_000_000_000, 0, 0, BATTLE_DAY, 0, 0);

            List<BattleOpponent> opponents = battleRepository.findOpponents(selfId, 1000);
            Assertions.assertEquals(firstId, opponents.getFirst().userId());
            Assertions.assertTrue(opponents.stream().anyMatch(o -> o.userId() == secondId));
            Assertions.assertTrue(opponents.stream().noneMatch(o -> o.userId() == selfId));
            Assertions.assertTrue(opponents.stream().noneMatch(o -> o.userId() == incompleteId));

            List<TopPlayer> top = battleRepository.findTop(1000, 1000);
            Assertions.assertEquals(firstId, top.getFirst().userId());
            Assertions.assertEquals(2_000_000_000, top.getFirst().rating());
            Assertions.assertEquals(top.size(),
                    top.stream().map(TopPlayer::place).distinct().count());
            Assertions.assertTrue(top.stream().anyMatch(p -> p.userId() == selfId));
            Assertions.assertTrue(top.stream().anyMatch(p -> p.userId() == secondId));

            TopPlayer firstPlace = battleRepository.findPlayerPlace(firstId, 1000);
            Assertions.assertEquals(1, firstPlace.place());
            Assertions.assertEquals(2_000_000_000, firstPlace.rating());

            Assertions.assertThrows(UserNotFoundException.class,
                    () -> battleRepository.findPlayerPlace(Long.MAX_VALUE - 1, 1000));
        } finally {
            cleanup(selfId, firstId, secondId, incompleteId);
        }
    }

    @Test
    @DisplayName("Сохраняет историю боёв и находит недавние награды")
    void recordsAndQueriesBattleHistory() throws Exception {
        long attackerId = uniqueUserId();
        long defenderId = uniqueUserId();
        userRepository.save(userObject(attackerId, "HistoryAttacker"));
        userRepository.save(userObject(defenderId, "HistoryDefender"));
        try {
            List<Hero> deck = List.of(
                    new Hero(1L, "One", HeroRarity.COMMON, 10, 10, 10, ""),
                    new Hero(2L, "Two", HeroRarity.COMMON, 10, 10, 10, ""),
                    new Hero(3L, "Three", HeroRarity.COMMON, 10, 10, 10, ""));
            Instant occurredAt = Instant.parse("2026-01-01T12:00:00Z");
            BattleHistoryRepository historyRepository =
                    new PostgresBattleHistoryRepository(connectionFactory);
            historyRepository.record(new BattleHistoryEntry(
                    attackerId,
                    defenderId,
                    false,
                    "HistoryDefender",
                    BATTLE_DAY,
                    occurredAt,
                    true,
                    new BattleRewards(100, 25, false),
                    BattleRewards.none(),
                    deck,
                    deck));
            historyRepository.record(new BattleHistoryEntry(
                    attackerId,
                    null,
                    true,
                    "Bot",
                    BATTLE_DAY,
                    occurredAt.plusSeconds(1),
                    true,
                    new BattleRewards(15, 0, false),
                    BattleRewards.none(),
                    deck,
                    deck));

            Assertions.assertEquals(Optional.of(occurredAt.plusSeconds(1)),
                    historyRepository.findLastBattleAt(attackerId));
            Assertions.assertTrue(historyRepository.hasRecentRewardedBattle(
                    attackerId, defenderId, occurredAt.minusSeconds(1)));
            Assertions.assertFalse(historyRepository.hasRecentRewardedBattle(
                    attackerId, defenderId, occurredAt.plusSeconds(10)));
            Assertions.assertTrue(historyRepository.hasRecentRewardedBattle(
                    defenderId, attackerId, occurredAt.minusSeconds(1)));
        } finally {
            cleanup(attackerId, defenderId);
        }
    }

    @Test
    @DisplayName("Команды /deck, /battle и /top работают через диалоговый слой")
    void runsBattleCommandsThroughDialog() throws Exception {
        long attackerId = uniqueUserId();
        long defenderId = uniqueUserId();
        long chatId = attackerId + 1;
        userRepository.save(userObject(attackerId, "PlayerOne"));
        userRepository.save(userObject(defenderId, "PlayerTwo"));
        try {
            saveDeck(attackerId, 3);
            saveDeck(defenderId, 3);

            InMemoryHeroRepository heroes = new InMemoryHeroRepository();
            for (int index = 1; index <= 3; index++) {
                heroes.save(new Hero(index, "Hero" + index,
                        HeroRarity.COMMON, 10, 10, 10, ""));
            }
            UserService userService = new UserServiceImpl(userRepository);
            HeroService heroService = new HeroServiceImpl(heroes, new java.util.Random());
            DeckService deckService = new DeckServiceImpl(
                    new PostgresDeckRepository(connectionFactory),
                    new PostgresUserCardRepository(connectionFactory));

            BattleConfig battleConfig = BattleConfig.defaults();
            BattleRenderer renderer = new BattleRenderer("💎");
            List<Outgoing> notifications = new ArrayList<>();
            Bot sender = (message, chat) -> notifications.add(new Outgoing(chat, message));
            BattleNotifier notifier = new BattleNotificationSender(renderer, () -> sender);
            Clock clock = Clock.fixed(
                    Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
            BattleService battleService = new BattleServiceImpl(
                    battleRepository,
                    new PostgresBattleHistoryRepository(connectionFactory),
                    new BattleDeckLoader(deckService, heroes),
                    userService,
                    new BattleEngineImpl(0, 1.5, new ScriptedRandom()),
                    new BotDeckFactory(heroService, new ScriptedRandom()),
                    new BattleRewardsPolicyImpl(battleConfig),
                    notifier,
                    new BattleReportFactory(
                            battleConfig.dailyPvpRewardLimit(),
                            battleConfig.dailyBotRewardLimit()),
                    new BattleDayProvider(0, clock),
                    new BattleGuard(),
                    battleConfig.initialRating(),
                    battleConfig.dailyBotRewardLimit(),
                    battleConfig.battleCooldownSeconds(),
                    battleConfig.antiFarmCooldownSeconds(),
                    clock,
                    new ScriptedRandom(0));

            CommandMessages messages = new CommandMessages();
            CallbackCodec codec = new CallbackCodec();
            RandomTokenGenerator tokens = new RandomTokenGenerator(new SecureRandom());
            CommandRegistry registry = new CommandRegistry(List.of(
                    new RegisteringCommand(new DeckCommand(
                            deckService, heroes, tokens, codec, messages), userService),
                    new RegisteringCommand(new BattleCommand(
                            battleService, battleConfig.botLevels(), renderer, "💎",
                            battleConfig.dailyBotRewardLimit(),
                            tokens, codec, messages), userService),
                    new RegisteringCommand(new TopCommand(
                            battleService, renderer, 10), userService),
                    new RegisteringCommand(new CancelCommand(), userService)
            ));
            DialogService dialog = new DialogService(
                    registry,
                    new InMemoryDialogSessionStore(),
                    codec,
                    messages,
                    clock,
                    Duration.ofMinutes(30));

            List<Outgoing> deck = dialog.handle(
                    attackerId, chatId, "PlayerOne",
                    new UserInput(UserInput.Source.MESSAGE, "/deck"));
            Assertions.assertTrue(anyText(deck, "Твоя колода"));
            Assertions.assertTrue(anyText(deck, "Hero1"));

            dialog.handle(attackerId, chatId, "PlayerOne",
                    new UserInput(UserInput.Source.MESSAGE, "/cancel"));

            List<Outgoing> battleMenu = dialog.handle(
                    attackerId, chatId, "PlayerOne",
                    new UserInput(UserInput.Source.MESSAGE, "/battle"));
            Assertions.assertTrue(anyText(battleMenu, "Арена"));

            String randomCallback = callbackData(battleMenu, codec);
            List<Outgoing> battleResult = dialog.handle(
                    attackerId, chatId, "PlayerOne",
                    callbackInput(randomCallback, codec));
            Assertions.assertTrue(anyText(battleResult, "PvP-бой"));
            Assertions.assertTrue(anyText(battleResult, "Победа"));
            Assertions.assertFalse(notifications.isEmpty());
            Assertions.assertTrue(anyText(notifications, "На тебя напали"));
            Assertions.assertEquals(1, historyCount(attackerId));

            String secondRandom = callbackData(battleResult, codec);
            List<Outgoing> blockedOpponent = dialog.handle(
                    attackerId, chatId, "PlayerOne",
                    callbackInput(secondRandom, codec));
            Assertions.assertTrue(anyText(blockedOpponent, "Сейчас нет доступных соперников"));

            PlayerBattleState attackerState = battleRepository.getState(
                    attackerId, battleConfig.initialRating(), BATTLE_DAY);
            Assertions.assertEquals(1025, attackerState.rating());
            Assertions.assertEquals(1, attackerState.wins());
            Assertions.assertEquals(1, attackerState.attacksToday());
            PlayerBattleState defenderState = battleRepository.getState(
                    defenderId, battleConfig.initialRating(), BATTLE_DAY);
            Assertions.assertEquals(1000, defenderState.rating());
            Assertions.assertEquals(1, defenderState.losses());
            Assertions.assertEquals(100, balance(attackerId));
            Assertions.assertEquals(0, balance(defenderId));

            dialog.handle(attackerId, chatId, "PlayerOne",
                    new UserInput(UserInput.Source.MESSAGE, "/cancel"));

            List<Outgoing> top = dialog.handle(
                    attackerId, chatId, "PlayerOne",
                    new UserInput(UserInput.Source.MESSAGE, "/top"));
            Assertions.assertTrue(anyText(top, "Топ игроков"));
            Assertions.assertTrue(anyText(top, "PlayerOne"));
            Assertions.assertTrue(anyText(top, "PlayerTwo"));
        } finally {
            cleanup(attackerId, defenderId);
        }
    }

    private DatabaseConfig databaseConfig() {
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        Assertions.assertNotNull(url, "DB_URL must be set");
        Assertions.assertNotNull(user, "DB_USER must be set");
        Assertions.assertNotNull(password, "DB_PASSWORD must be set");
        return new DatabaseConfig(url, user, password);
    }

    private User userObject(long userId, String name) throws Exception {
        return TestUser.of(userId, PlayerName.of(name), null, 0, 0, 0, NOW, NOW);
    }

    private void saveState(long userId, int rating, int wins, int losses,
                           LocalDate day, int attacks, int botWins) throws Exception {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO player_battle_state
                         (user_id, rating, wins, losses, battle_day, attacks_today, bot_wins_today)
                     VALUES (?, ?, ?, ?, ?, ?, ?)
                     ON CONFLICT (user_id) DO UPDATE SET
                         rating = EXCLUDED.rating,
                         wins = EXCLUDED.wins,
                         losses = EXCLUDED.losses,
                         battle_day = EXCLUDED.battle_day,
                         attacks_today = EXCLUDED.attacks_today,
                         bot_wins_today = EXCLUDED.bot_wins_today
                     """)) {
            statement.setLong(1, userId);
            statement.setInt(2, rating);
            statement.setInt(3, wins);
            statement.setInt(4, losses);
            statement.setDate(5, java.sql.Date.valueOf(day));
            statement.setInt(6, attacks);
            statement.setInt(7, botWins);
            statement.executeUpdate();
        }
    }

    private void saveDeck(long userId, int slots) throws Exception {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO deck_slots (user_id, slot, hero_id) VALUES (?, ?, ?)")) {
            for (int slot = 1; slot <= slots; slot++) {
                statement.setLong(1, userId);
                statement.setInt(2, slot);
                statement.setLong(3, slot);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private int balance(long userId) throws Exception {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT balance FROM users WHERE telegram_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                Assertions.assertTrue(resultSet.next(), "User must exist");
                return resultSet.getInt(1);
            }
        }
    }

    private void cleanup(long... userIds) {
        try (Connection connection = connectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                for (long userId : userIds) {
                    delete(connection, "DELETE FROM battle_history WHERE attacker_id = ?", userId);
                    delete(connection, "DELETE FROM battle_history WHERE defender_id = ?", userId);
                    delete(connection, "DELETE FROM player_battle_state WHERE user_id = ?", userId);
                    delete(connection, "DELETE FROM deck_slots WHERE user_id = ?", userId);
                    delete(connection, "DELETE FROM users WHERE telegram_id = ?", userId);
                }
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to clean up smoke test data", exception);
        }
    }

    private int historyCount(long userId) throws Exception {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM battle_history WHERE attacker_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                Assertions.assertTrue(resultSet.next());
                return resultSet.getInt(1);
            }
        }
    }

    private boolean anyText(List<Outgoing> effects, String expected) {
        return effects.stream()
                .map(outgoing -> outgoing.message().text())
                .anyMatch(text -> text.contains(expected));
    }

    private String callbackData(List<Outgoing> effects, CallbackCodec codec) {
        return effects.stream()
                .flatMap(outgoing -> outgoing.message().buttons().stream())
                .flatMap(List::stream)
                .map(Button::callbackData)
                .filter(data -> data != null
                        && codec.decode(data)
                        .map(callback -> "random".equals(callback.action()))
                        .orElse(false))
                .findFirst()
                .orElseThrow();
    }

    private UserInput callbackInput(String raw, CallbackCodec codec) {
        return new UserInput(
                UserInput.Source.CALLBACK,
                raw,
                codec.decode(raw));
    }

    private void delete(Connection connection, String sql, long userId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    private long uniqueUserId() {
        return 800_000_000L + ThreadLocalRandom.current().nextLong(1_000_000);
    }
}
