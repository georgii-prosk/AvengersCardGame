package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.ActiveCommand;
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
import com.avengers.cardgame.model.NonEmptyList;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.PromoService;
import com.avengers.cardgame.service.impl.ConfigAdminAccess;
import com.avengers.cardgame.service.impl.PromoServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

/**
 * Тесты для {@link PromoAdminCommand}.
 */
class PromoAdminCommandTest {

    private static final long ADMIN_ID = 1L;
    private static final long USER_ID = 2L;
    private static final long CHAT_ID = 10L;
    private static final String CODE = "PROMO_2026";

    private final Hero hero = new Hero(10L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");

    private InMemoryPromoRepository promoRepository;
    private PromoService promoService;
    private CallbackCodec codec;
    private PromoAdminCommand command;
    private Clock clock;

    @BeforeEach
    void setUp() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        InMemoryUserCardRepository cards = new InMemoryUserCardRepository(users);
        promoRepository = new InMemoryPromoRepository(users, cards);
        clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        promoService = new PromoServiceImpl(
                promoRepository,
                new FakeHeroService(List.of(hero)),
                clock);
        AdminAccess adminAccess = new ConfigAdminAccess(Set.of(ADMIN_ID));
        codec = new CallbackCodec();
        command = new PromoAdminCommand(
                promoService,
                adminAccess,
                () -> "token",
                codec,
                new CommandMessages());
    }

    @Test
    @DisplayName("Не пускает неадминистратора")
    void rejectsNonAdmin() throws Exception {
        CommandStart start = command.start(context(USER_ID), List.of());

        Assertions.assertEquals("Недостаточно прав.", message(start));
        Assertions.assertTrue(start.activeCommand().isEmpty());
    }

    @Test
    @DisplayName("Показывает пустой список")
    void showsEmptyList() throws Exception {
        CommandStart start = command.start(context(ADMIN_ID), List.of());

        Assertions.assertEquals(
                "Промокодов пока нет. Создайте: /promo_create", message(start));
    }

    @Test
    @DisplayName("Показывает промокод и кнопку переключения")
    void showsPromoCodeWithButton() throws Exception {
        createPromo();

        CommandStart start = command.start(context(ADMIN_ID), List.of());

        String text = message(start);
        Assertions.assertTrue(text.contains("PROMO_2026"));
        Assertions.assertTrue(text.contains("активен"));
        Assertions.assertEquals(1, start.effects().getFirst().message().buttons().size());
    }

    @Test
    @DisplayName("Переключает промокод по callback")
    void togglesPromoCode() throws Exception {
        createPromo();
        CommandStart start = command.start(context(ADMIN_ID), List.of());
        ActiveCommand active = start.activeCommand().orElseThrow();
        String callback = codec.encode(active.token(), "toggle", CODE);

        CommandOutcome outcome = active.handle(
                context(ADMIN_ID),
                new UserInput(UserInput.Source.CALLBACK, callback,
                        codec.decode(callback)));

        Assertions.assertFalse(promoRepository.findByCode(CODE).orElseThrow().active());
        Assertions.assertTrue(message(outcome).contains("отключён"));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Сообщает о неизвестном коде")
    void reportsUnknownCode() throws Exception {
        CommandStart start = command.start(context(ADMIN_ID), List.of());
        ActiveCommand active = start.activeCommand().orElseThrow();
        String callback = codec.encode(active.token(), "toggle", "MISSING");

        CommandOutcome outcome = active.handle(
                context(ADMIN_ID),
                new UserInput(UserInput.Source.CALLBACK, callback,
                        codec.decode(callback)));

        Assertions.assertEquals("Промокод не найден.", message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Отменяется без сообщения при переходе к другой команде")
    void cancelsWithoutMessage() throws Exception {
        CommandStart start = command.start(context(ADMIN_ID), List.of());
        ActiveCommand active = start.activeCommand().orElseThrow();

        CommandOutcome outcome = active.cancel(context(ADMIN_ID));

        Assertions.assertTrue(outcome.effects().isEmpty());
    }

    @Test
    @DisplayName("Обновляет список по текстовой команде")
    void refreshesList() throws Exception {
        createPromo();
        CommandStart start = command.start(context(ADMIN_ID), List.of());
        ActiveCommand active = start.activeCommand().orElseThrow();

        CommandOutcome outcome = active.handle(
                context(ADMIN_ID),
                new UserInput(UserInput.Source.MESSAGE, "обновить"));

        Assertions.assertTrue(message(outcome).contains(CODE));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    private void createPromo() throws Exception {
        promoService.create(new PromoDraft.Confirmation(
                ADMIN_ID,
                CODE,
                5,
                LocalDate.now(clock).plusDays(1),
                new NonEmptyList<>(List.of(new PromoReward.Gems(10)))));
    }

    private CommandContext context(long userId) {
        return new CommandContext(userId, CHAT_ID, "Admin");
    }

    private String message(CommandStart start) {
        return start.effects().getFirst().message().text();
    }

    private String message(CommandOutcome outcome) {
        return outcome.effects().getFirst().message().text();
    }
}
