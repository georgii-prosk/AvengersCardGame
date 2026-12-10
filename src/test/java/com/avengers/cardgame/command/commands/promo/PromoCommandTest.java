package com.avengers.cardgame.command.commands.promo;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.fakes.FakeHeroService;
import com.avengers.cardgame.fakes.InMemoryPromoRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.service.PromoService;
import com.avengers.cardgame.service.impl.PromoServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Тесты для {@link PromoCommand}.
 */
class PromoCommandTest {

    private static final long USER_ID = 1L;
    private static final long SECOND_USER_ID = 2L;
    private static final long CHAT_ID = 10L;
    private static final String CODE = "PROMO_2026";
    private static final String PROMPT = "🎟 Введите код промокода.";
    private static final LocalDate EXPIRES_ON = LocalDate.of(2030, 1, 1);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private final Hero hero = new Hero(10L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");

    private InMemoryUserRepository users;
    private InMemoryPromoRepository promoRepository;
    private PromoService promoService;
    private PromoCommand command;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        InMemoryUserCardRepository cards = new InMemoryUserCardRepository(users);
        promoRepository = new InMemoryPromoRepository(users, cards);
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        promoService = new PromoServiceImpl(
                promoRepository,
                new FakeHeroService(List.of(hero)),
                clock);
        command = new PromoCommand(
                promoService,
                () -> "token",
                new CallbackCodec(),
                new CommandMessages(),
                "💎",
                "🧩");
    }

    @Test
    @DisplayName("Старт команды просит ввести код отдельным сообщением")
    void startsAndPromptsForCode() throws Exception {
        CommandStart start = command.start(context(USER_ID), List.of());

        Assertions.assertEquals(PROMPT, message(start));
        Assertions.assertTrue(start.activeCommand().isPresent());
    }

    @Test
    @DisplayName("Пустой ввод повторяет приглашение")
    void blankInputRepeatsPrompt() throws Exception {
        CommandStart start = command.start(context(USER_ID), List.of());

        CommandOutcome outcome = handle(start, USER_ID, "   ");

        Assertions.assertEquals(PROMPT, message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Активирует промокод и показывает награды")
    void activatesPromoAndRendersRewards() throws Exception {
        registerUser(USER_ID);
        createCode(0, EXPIRES_ON, true,
                new PromoReward.Gems(100), new PromoReward.Shards(20));
        CommandStart start = command.start(context(USER_ID), List.of());

        CommandOutcome outcome = handle(start, USER_ID, CODE);

        String text = message(outcome);
        Assertions.assertTrue(text.contains("Промокод PROMO_2026 активирован"));
        Assertions.assertTrue(text.contains("💎 +100"));
        Assertions.assertTrue(text.contains("🧩 +20"));
        Assertions.assertTrue(text.contains("Баланс: 100 💎"));
        Assertions.assertTrue(text.contains("Кусочки: 20 🧩"));
        Assertions.assertTrue(outcome.next().isEmpty());
    }

    @Test
    @DisplayName("Показывает героя в списке наград")
    void rendersHeroReward() throws Exception {
        registerUser(USER_ID);
        createCode(0, EXPIRES_ON, true,
                new PromoReward.HeroReward(hero));
        CommandStart start = command.start(context(USER_ID), List.of());

        String text = message(handle(start, USER_ID, CODE));

        Assertions.assertTrue(text.contains("Pepper"));
        Assertions.assertTrue(text.contains("Обычная"));
    }

    @Test
    @DisplayName("Сообщает, что промокод не найден, и просит ввести код снова")
    void reportsNotFound() throws Exception {
        registerUser(USER_ID);
        CommandStart start = command.start(context(USER_ID), List.of());

        CommandOutcome outcome = handle(start, USER_ID, "MISSING");

        Assertions.assertEquals("Промокод не найден.", message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Сообщает о повторной активации")
    void reportsAlreadyActivated() throws Exception {
        registerUser(USER_ID);
        createCode(0, EXPIRES_ON, true, new PromoReward.Gems(10));
        promoService.activate(USER_ID, CODE);
        CommandStart start = command.start(context(USER_ID), List.of());

        String text = message(handle(start, USER_ID, CODE));

        Assertions.assertEquals("Вы уже активировали этот промокод.", text);
    }

    @Test
    @DisplayName("Сообщает об отключённом промокоде")
    void reportsInactive() throws Exception {
        registerUser(USER_ID);
        createCode(0, EXPIRES_ON, false, new PromoReward.Gems(10));
        CommandStart start = command.start(context(USER_ID), List.of());

        String text = message(handle(start, USER_ID, CODE));

        Assertions.assertEquals("Промокод отключён.", text);
    }

    @Test
    @DisplayName("Сообщает об истёкшем промокоде")
    void reportsExpired() throws Exception {
        registerUser(USER_ID);
        createCode(0, LocalDate.of(2025, 12, 31), true,
                new PromoReward.Gems(10));
        CommandStart start = command.start(context(USER_ID), List.of());

        String text = message(handle(start, USER_ID, CODE));

        Assertions.assertEquals("Срок действия промокода истёк.", text);
    }

    @Test
    @DisplayName("Сообщает об исчерпанном лимите")
    void reportsExhausted() throws Exception {
        registerUser(USER_ID);
        registerUser(SECOND_USER_ID);
        createCode(1, EXPIRES_ON, true, new PromoReward.Gems(10));
        promoService.activate(USER_ID, CODE);
        CommandStart start = command.start(context(SECOND_USER_ID), List.of());

        String text = message(handle(start, SECOND_USER_ID, CODE));

        Assertions.assertEquals("Лимит активаций промокода исчерпан.", text);
    }

    @Test
    @DisplayName("Сообщает о некорректном коде")
    void reportsInvalidCode() throws Exception {
        registerUser(USER_ID);
        CommandStart start = command.start(context(USER_ID), List.of());

        String text = message(handle(start, USER_ID, "BAD-CODE"));

        Assertions.assertEquals("Некорректный промокод.", text);
    }

    @Test
    @DisplayName("Сообщает о ненайденном пользователе")
    void reportsUnknownUser() throws Exception {
        createCode(0, EXPIRES_ON, true, new PromoReward.Gems(10));
        CommandStart start = command.start(context(USER_ID), List.of());

        String text = message(handle(start, USER_ID, CODE));

        Assertions.assertEquals("Пользователь не найден. Начните с /start.", text);
    }

    private CommandContext context(long userId) {
        return new CommandContext(userId, CHAT_ID, "Player");
    }

    private CommandOutcome handle(CommandStart start, long userId, String code) throws Exception {
        return start.activeCommand().orElseThrow().handle(
                context(userId), new UserInput(UserInput.Source.MESSAGE, code));
    }

    private void registerUser(long userId) throws Exception {
        users.save(TestUser.of(
                userId,
                PlayerName.of("Player"),
                null,
                0,
                0,
                0,
                NOW,
                NOW
        ));
    }

    private void createCode(
            int limit,
            LocalDate expiresOn,
            boolean active,
            PromoReward... rewards
    ) throws Exception {
        promoRepository.create(new PromoCode(
                0L,
                CODE,
                limit,
                expiresOn,
                active,
                List.of(rewards),
                0
        ));
    }

    private String message(CommandStart start) {
        return start.effects().getFirst().message().text();
    }

    private String message(CommandOutcome outcome) {
        return outcome.effects().getFirst().message().text();
    }
}
