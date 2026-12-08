package com.avengers.cardgame.smoke;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRegistry;
import com.avengers.cardgame.command.RegisteringCommand;
import com.avengers.cardgame.command.RandomTokenGenerator;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.command.commands.promo.PromoCommand;
import com.avengers.cardgame.command.commands.promo.admin.PromoAdminCommand;
import com.avengers.cardgame.command.commands.promo.admin.PromoCreateCommand;
import com.avengers.cardgame.config.ConnectionFactory;
import com.avengers.cardgame.config.DatabaseConfig;
import com.avengers.cardgame.config.DatabaseMigrator;
import com.avengers.cardgame.config.PromoConfig;
import com.avengers.cardgame.dialog.DialogService;
import com.avengers.cardgame.dialog.InMemoryDialogSessionStore;
import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.NonEmptyList;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.repository.PromoRepository;
import com.avengers.cardgame.repository.UserRepository;
import com.avengers.cardgame.repository.impl.InMemoryHeroRepository;
import com.avengers.cardgame.repository.impl.PostgresPromoRepository;
import com.avengers.cardgame.repository.impl.PostgresUserRepository;
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.HeroService;
import com.avengers.cardgame.service.PromoDraftService;
import com.avengers.cardgame.service.PromoService;
import com.avengers.cardgame.service.UserService;
import com.avengers.cardgame.service.impl.ConfigAdminAccess;
import com.avengers.cardgame.service.impl.HeroServiceImpl;
import com.avengers.cardgame.service.impl.PromoDraftServiceImpl;
import com.avengers.cardgame.service.impl.PromoServiceImpl;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Ручной smoke-тест промокодов на реальной PostgreSQL.
 * <p>
 * Запускается только при {@code RUN_PROMO_SMOKE=true}; обычный {@code mvn test}
 * его пропускает.
 */
class PromoPostgresSmokeTest {

    private static final String RUN_FLAG = "RUN_PROMO_SMOKE";

    private ConnectionFactory connectionFactory;
    private UserRepository userRepository;
    private PromoRepository promoRepository;
    private PromoService promoService;
    private Clock clock;

    @BeforeEach
    void setUp() {
        Assumptions.assumeTrue(Boolean.parseBoolean(System.getenv(RUN_FLAG)),
                "Set RUN_PROMO_SMOKE=true to run the PostgreSQL smoke test");

        DatabaseConfig databaseConfig = databaseConfig();
        new DatabaseMigrator(databaseConfig).migrate();

        connectionFactory = new ConnectionFactory(databaseConfig);
        userRepository = new PostgresUserRepository(connectionFactory);
        promoRepository = new PostgresPromoRepository(connectionFactory);
        HeroService heroService = new HeroServiceImpl(
                new InMemoryHeroRepository(), new Random());
        clock = Clock.systemUTC();
        promoService = new PromoServiceImpl(promoRepository, heroService, clock);
    }

    @Test
    @DisplayName("Сервис создаёт и активирует промокод в PostgreSQL")
    void activatesPromoInPostgres() throws Exception {
        long userId = uniqueUserId();
        String code = uniqueCode();
        LocalDateTime now = LocalDateTime.now(clock);
        userRepository.save(TestUser.of(
                userId,
                PlayerName.of("SmokeTest"),
                null,
                0,
                0,
                0,
                now,
                now
        ));

        Long promoCodeId = null;
        try {
            promoCodeId = createPromo(code,
                    LocalDate.now(clock).plusDays(1),
                    new PromoReward.Gems(100),
                    new PromoReward.Shards(50)).id();

            PromoActivationResult result = promoService.activate(userId, code);

            Assertions.assertEquals(code, result.code());
            Assertions.assertEquals(100, result.balance());
            Assertions.assertEquals(50, result.shards());
            Assertions.assertEquals(2, result.grantedRewards().size());

            PromoCode stored = promoRepository.findByCode(code).orElseThrow();
            Assertions.assertEquals(1, stored.activationCount());

            try (Connection connection = connectionFactory.getConnection()) {
                assertUserBalances(connection, userId, 50);
                assertActivation(connection, promoCodeId, userId, "gems", "shards");
            }

            Assertions.assertThrows(PromoAlreadyActivatedException.class,
                    () -> promoService.activate(userId, code));
        } finally {
            cleanup(promoCodeId, userId);
        }
    }

    @Test
    @DisplayName("DialogService проводит /promo и отдельный ввод кода через PostgreSQL")
    void activatesPromoThroughDialogService() throws Exception {
        long userId = uniqueUserId();
        long chatId = userId + 1;
        String code = uniqueCode();
        Long promoCodeId = null;
        try {
            promoCodeId = createPromo(code,
                    LocalDate.now(clock).plusDays(1),
                    new PromoReward.Gems(100),
                    new PromoReward.Shards(50)).id();

            CommandMessages messages = new CommandMessages();
            CallbackCodec codec = new CallbackCodec();
            TokenGenerator tokens = new RandomTokenGenerator(new SecureRandom());
            UserService userService = new UserServiceImpl(userRepository);
            PromoCommand promoCommand = new PromoCommand(
                    promoService, tokens, codec, messages, "💎", "🧩");
            CommandRegistry registry = new CommandRegistry(
                    List.of(new RegisteringCommand(promoCommand, userService)));
            DialogService dialogService = new DialogService(
                    registry,
                    new InMemoryDialogSessionStore(),
                    codec,
                    messages,
                    clock,
                    Duration.ofMinutes(30));

            List<Outgoing> prompt = dialogService.handle(
                    userId, chatId, "Smoke",
                    new UserInput(UserInput.Source.MESSAGE, "/promo"));
            Assertions.assertTrue(prompt.getFirst().message().text()
                    .contains("Введите код промокода"));

            List<Outgoing> activated = dialogService.handle(
                    userId, chatId, "Smoke",
                    new UserInput(UserInput.Source.MESSAGE, code));
            String activatedText = activated.getFirst().message().text();
            Assertions.assertTrue(activatedText.contains("Промокод " + code + " активирован"));
            Assertions.assertTrue(activatedText.contains("💎 +100"));
            Assertions.assertTrue(activatedText.contains("🧩 +50"));

            PromoCode stored = promoRepository.findByCode(code).orElseThrow();
            Assertions.assertEquals(1, stored.activationCount());
            try (Connection connection = connectionFactory.getConnection()) {
                assertUserBalances(connection, userId, 50);
                assertActivation(connection, promoCodeId, userId, "gems", "shards");
            }

            dialogService.handle(userId, chatId, "Smoke",
                    new UserInput(UserInput.Source.MESSAGE, "/promo"));
            List<Outgoing> repeated = dialogService.handle(
                    userId, chatId, "Smoke",
                    new UserInput(UserInput.Source.MESSAGE, code));
            Assertions.assertEquals(
                    "Вы уже активировали этот промокод.",
                    repeated.getFirst().message().text());
        } finally {
            cleanup(promoCodeId, userId);
        }
    }

    @Test
    @DisplayName("Админ создаёт промокод через /promo_create, игрок активирует через /promo")
    void createsAndActivatesPromoThroughAdminDialog() throws Exception {
        long adminId = uniqueUserId();
        long playerId = uniqueUserId();
        long adminChatId = adminId + 1;
        long playerChatId = playerId + 1;
        String code = uniqueCode();
        Long promoCodeId = null;
        try {
            DialogService dialogService = adminDialogService(adminId);
            CallbackCodec codec = new CallbackCodec();

            String codePrompt = message(dialogService.handle(
                    adminId, adminChatId, "Admin",
                    new UserInput(UserInput.Source.MESSAGE, "/promo_create")));
            Assertions.assertTrue(codePrompt.contains("Введите код"));

            String limitPrompt = message(dialogService.handle(
                    adminId, adminChatId, "Admin",
                    new UserInput(UserInput.Source.MESSAGE, code)));
            Assertions.assertTrue(limitPrompt.contains("лимит"));

            String expiryPrompt = message(dialogService.handle(
                    adminId, adminChatId, "Admin",
                    new UserInput(UserInput.Source.MESSAGE, "0")));
            Assertions.assertTrue(expiryPrompt.contains("дату"));

            String rewardPrompt = message(dialogService.handle(
                    adminId, adminChatId, "Admin",
                    new UserInput(UserInput.Source.MESSAGE, "-")));
            Assertions.assertTrue(rewardPrompt.contains("награду"));

            List<Outgoing> addedReward = dialogService.handle(
                    adminId, adminChatId, "Admin",
                    new UserInput(UserInput.Source.MESSAGE, "gems:100"));
            Assertions.assertTrue(message(addedReward).contains("Уже добавлено"));

            String finishCallback = callbackData(addedReward, "finish", codec);
            List<Outgoing> confirmation = dialogService.handle(
                    adminId, adminChatId, "Admin",
                    callbackInput(finishCallback, codec));
            Assertions.assertTrue(message(confirmation).contains("Код: " + code));

            String confirmCallback = callbackData(confirmation, "confirm", codec);
            String created = message(dialogService.handle(
                    adminId, adminChatId, "Admin",
                    callbackInput(confirmCallback, codec)));
            Assertions.assertEquals("✅ Промокод " + code + " создан.", created);

            PromoCode stored = promoRepository.findByCode(code).orElseThrow();
            promoCodeId = stored.id();
            Assertions.assertEquals(1, stored.rewards().size());

            String denied = message(dialogService.handle(
                    playerId, playerChatId, "Player",
                    new UserInput(UserInput.Source.MESSAGE, "/promo_create")));
            Assertions.assertEquals("Недостаточно прав.", denied);

            String playerPrompt = message(dialogService.handle(
                    playerId, playerChatId, "Player",
                    new UserInput(UserInput.Source.MESSAGE, "/promo")));
            Assertions.assertTrue(playerPrompt.contains("Введите код"));

            String activated = message(dialogService.handle(
                    playerId, playerChatId, "Player",
                    new UserInput(UserInput.Source.MESSAGE, code)));
            Assertions.assertTrue(activated.contains("Промокод " + code + " активирован"));
            Assertions.assertTrue(activated.contains("💎 +100"));

            List<Outgoing> adminList = dialogService.handle(
                    adminId, adminChatId, "Admin",
                    new UserInput(UserInput.Source.MESSAGE, "/promo_admin"));
            Assertions.assertTrue(message(adminList).contains(code));

            String toggleOff = callbackData(adminList, "toggle", codec);
            List<Outgoing> disabled = dialogService.handle(
                    adminId, adminChatId, "Admin",
                    callbackInput(toggleOff, codec));
            Assertions.assertFalse(promoRepository.findByCode(code).orElseThrow().active());

            String toggleOn = callbackData(disabled, "toggle", codec);
            dialogService.handle(
                    adminId, adminChatId, "Admin",
                    callbackInput(toggleOn, codec));
            Assertions.assertTrue(promoRepository.findByCode(code).orElseThrow().active());

            try (Connection connection = connectionFactory.getConnection()) {
                assertUserBalances(connection, playerId, 0);
                assertActivation(connection, promoCodeId, playerId, "gems");
            }
        } finally {
            cleanup(promoCodeId, adminId, playerId);
        }
    }

    private DialogService adminDialogService(long adminId) {
        CommandMessages messages = new CommandMessages();
        CallbackCodec codec = new CallbackCodec();
        TokenGenerator tokens = new RandomTokenGenerator(new SecureRandom());
        UserService userService = new UserServiceImpl(userRepository);
        PromoDraftService draftService = new PromoDraftServiceImpl(
                promoService, new PromoConfig(10));
        AdminAccess adminAccess = new ConfigAdminAccess(Set.of(adminId));
        InMemoryHeroRepository heroRepository = new InMemoryHeroRepository();
        PromoCommand promoCommand = new PromoCommand(
                promoService, tokens, codec, messages, "💎", "🧩");
        PromoCreateCommand createCommand = new PromoCreateCommand(
                draftService, adminAccess, heroRepository, tokens, codec, messages,
                "💎", "🧩");
        PromoAdminCommand adminCommand = new PromoAdminCommand(
                promoService, adminAccess, tokens, codec, messages);
        CommandRegistry registry = new CommandRegistry(List.of(
                new RegisteringCommand(promoCommand, userService),
                new RegisteringCommand(createCommand, userService),
                new RegisteringCommand(adminCommand, userService)));
        return new DialogService(
                registry,
                new InMemoryDialogSessionStore(),
                codec,
                messages,
                clock,
                Duration.ofMinutes(30));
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

    private PromoCode createPromo(
            String code,
            LocalDate expiresOn,
            PromoReward... rewards
    ) throws Exception {
        return promoService.create(new PromoDraft.Confirmation(
                0L,
                code,
                2,
                expiresOn,
                new NonEmptyList<>(List.of(rewards))
        ));
    }

    private long uniqueUserId() {
        return 900_000_000L + ThreadLocalRandom.current().nextLong(1_000_000);
    }

    private String uniqueCode() {
        return "SMOKE_" + (System.nanoTime() % 1_000_000);
    }

    private void assertUserBalances(
            Connection connection,
            long userId,
            int expectedShards
    ) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT balance, shards FROM users WHERE telegram_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                Assertions.assertTrue(resultSet.next(), "User must exist");
                Assertions.assertEquals(100, resultSet.getInt("balance"));
                Assertions.assertEquals(expectedShards, resultSet.getInt("shards"));
            }
        }
    }

    private void assertActivation(
            Connection connection,
            long promoCodeId,
            long userId,
            String... expectedRewardTypes
    ) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT granted_rewards::text AS rewards FROM promo_activations "
                        + "WHERE promo_code_id = ? AND user_id = ?")) {
            statement.setLong(1, promoCodeId);
            statement.setLong(2, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                Assertions.assertTrue(resultSet.next(), "Activation must exist");
                String rewards = resultSet.getString("rewards");
                for (String expectedRewardType : expectedRewardTypes) {
                    Assertions.assertTrue(rewards.contains("\"" + expectedRewardType + "\""));
                }
            }
        }
    }

    private void cleanup(Long promoCodeId, long... userIds) {
        try (Connection connection = connectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (promoCodeId != null) {
                    delete(connection, "DELETE FROM promo_activations WHERE promo_code_id = ?",
                            promoCodeId);
                    delete(connection, "DELETE FROM promo_codes WHERE id = ?", promoCodeId);
                }
                for (long userId : userIds) {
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

    private String message(List<Outgoing> effects) {
        return effects.getFirst().message().text();
    }

    private String callbackData(
            List<Outgoing> effects,
            String action,
            CallbackCodec codec
    ) {
        return effects.stream()
                .flatMap(outgoing -> outgoing.message().buttons().stream())
                .flatMap(List::stream)
                .map(Button::callbackData)
                .filter(data -> data != null
                        && codec.decode(data)
                        .map(callback -> action.equals(callback.action()))
                        .orElse(false))
                .findFirst()
                .orElseThrow();
    }

    private UserInput callbackInput(String raw, CallbackCodec codec) {
        return new UserInput(
                UserInput.Source.CALLBACK, raw, codec.decode(raw));
    }

    private void delete(Connection connection, String sql, long id) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }
}
