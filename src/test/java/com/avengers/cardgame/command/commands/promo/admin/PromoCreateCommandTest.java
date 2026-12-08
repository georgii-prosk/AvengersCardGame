package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.ActiveCommand;
import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.config.PromoConfig;
import com.avengers.cardgame.exception.PromoDraftNotFoundException;
import com.avengers.cardgame.fakes.FakeHeroService;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.fakes.InMemoryPromoRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.NonEmptyList;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.PromoDraftService;
import com.avengers.cardgame.service.PromoService;
import com.avengers.cardgame.service.impl.ConfigAdminAccess;
import com.avengers.cardgame.service.impl.PromoDraftServiceImpl;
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
 * Тесты для {@link PromoCreateCommand}.
 */
class PromoCreateCommandTest {

    private static final long ADMIN_ID = 1L;
    private static final long USER_ID = 2L;
    private static final long CHAT_ID = 10L;
    private static final long HERO_ID = 10L;
    private static final String CODE = "PROMO_2026";

    private final Hero hero = new Hero(HERO_ID, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");

    private InMemoryPromoRepository promoRepository;
    private PromoService promoService;
    private PromoDraftService draftService;
    private PromoCreateCommand command;
    private Clock clock;
    private final CallbackCodec codec = new CallbackCodec();

    @BeforeEach
    void setUp() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        InMemoryUserCardRepository cards = new InMemoryUserCardRepository(users);
        InMemoryHeroRepository heroRepository = new InMemoryHeroRepository();
        heroRepository.save(hero);
        promoRepository = new InMemoryPromoRepository(users, cards);
        clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        promoService = new PromoServiceImpl(
                promoRepository,
                new FakeHeroService(List.of(hero)),
                clock);
        draftService = new PromoDraftServiceImpl(promoService, new PromoConfig(10));
        AdminAccess adminAccess = new ConfigAdminAccess(Set.of(ADMIN_ID));
        command = new PromoCreateCommand(
                draftService,
                adminAccess,
                heroRepository,
                () -> "token",
                codec,
                new CommandMessages(),
                "💎",
                "🧩");
    }

    @Test
    @DisplayName("Не пускает неадминистратора")
    void rejectsNonAdmin() throws Exception {
        CommandStart start = command.start(context(USER_ID), List.of());

        Assertions.assertEquals("Недостаточно прав.", message(start));
        Assertions.assertTrue(start.activeCommand().isEmpty());
    }

    @Test
    @DisplayName("Проводит администратора по шагам и создаёт промокод")
    void createsPromoThroughWizard() throws Exception {
        ActiveCommand active = startAsAdmin();

        active = next(active, CODE.toLowerCase());
        active = next(active, "5");
        active = next(active, "2030-01-01");
        active = next(active, "gems:100");
        active = next(active, "shards:50");

        CommandOutcome confirmation = input(active, "готово");
        String confirmationText = message(confirmation);
        Assertions.assertTrue(confirmationText.contains("Код: PROMO_2026"));
        Assertions.assertTrue(confirmationText.contains("Лимит: 5"));
        Assertions.assertTrue(confirmationText.contains("2030-01-01"));
        Assertions.assertTrue(confirmationText.contains("💎 +100"));
        Assertions.assertTrue(confirmationText.contains("🧩 +50"));

        CommandOutcome created = input(next(confirmation), "да");

        Assertions.assertTrue(created.next().isEmpty());
        Assertions.assertEquals("✅ Промокод PROMO_2026 создан.", message(created));
        PromoCode stored = promoRepository.findByCode(CODE).orElseThrow();
        Assertions.assertEquals(5, stored.activationLimit());
        Assertions.assertEquals(2, stored.rewards().size());
        Assertions.assertTrue(stored.active());
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Повторяет шаг при некорректном коде")
    void retriesInvalidCode() throws Exception {
        ActiveCommand active = startAsAdmin();

        CommandOutcome outcome = input(active, "BAD-CODE");

        Assertions.assertTrue(message(outcome).contains("Некорректный код"));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Не даёт создать промокод с существующим кодом")
    void rejectsExistingCode() throws Exception {
        createExistingPromo();
        ActiveCommand active = startAsAdmin();

        CommandOutcome outcome = input(active, CODE);

        Assertions.assertEquals("Промокод с таким кодом уже существует.", message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Повторяет шаг при некорректном лимите")
    void retriesInvalidLimit() throws Exception {
        ActiveCommand active = toLimit();

        CommandOutcome outcome = input(active, "-1");

        Assertions.assertEquals("Лимит не может быть отрицательным.", message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Повторяет шаг при некорректной дате")
    void retriesInvalidExpiry() throws Exception {
        ActiveCommand active = toExpiry();

        CommandOutcome outcome = input(active, "not-a-date");

        Assertions.assertEquals("Дата должна быть в формате YYYY-MM-DD.", message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Повторяет шаг при некорректной награде")
    void retriesInvalidReward() throws Exception {
        ActiveCommand active = toReward();

        CommandOutcome outcome = input(active, "gems:0");

        Assertions.assertTrue(message(outcome).contains("Некорректная награда"));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Завершает награды кнопкой «Готово»")
    void finishesRewardsByButton() throws Exception {
        ActiveCommand active = next(toReward(), "gems:100");
        CommandOutcome outcome = callback(active, "finish");

        Assertions.assertTrue(message(outcome).contains("Проверьте промокод"));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Создаёт промокод кнопкой «Создать»")
    void confirmsByButton() throws Exception {
        CommandOutcome outcome = callback(toConfirmation(), "confirm");

        Assertions.assertTrue(outcome.next().isEmpty());
        Assertions.assertEquals("✅ Промокод PROMO_2026 создан.", message(outcome));
        Assertions.assertTrue(promoRepository.findByCode(CODE).isPresent());
    }

    @Test
    @DisplayName("Отменяет мастер кнопкой «Отмена»")
    void cancelsByButton() throws Exception {
        CommandOutcome outcome = callback(toReward(), "cancel");

        Assertions.assertTrue(outcome.next().isEmpty());
        Assertions.assertEquals("Действие отменено.", message(outcome));
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Возвращает назад кнопкой «Назад»")
    void backsByButton() throws Exception {
        CommandOutcome outcome = callback(toExpiry(), "back");

        Assertions.assertTrue(message(outcome).contains("лимит"));
        Assertions.assertInstanceOf(PromoDraft.NameSelection.class,
                draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Возврат с лимита ведёт к вводу кода")
    void backFromLimitReturnsToCode() throws Exception {
        CommandOutcome outcome = input(toLimit(), "назад");

        Assertions.assertTrue(message(outcome).contains("Введите код"));
        Assertions.assertInstanceOf(PromoDraft.NameSelection.class,
                draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Возврат со срока ведёт к лимиту")
    void backFromExpiryReturnsToLimit() throws Exception {
        CommandOutcome outcome = input(toExpiry(), "назад");

        Assertions.assertTrue(message(outcome).contains("лимит"));
        Assertions.assertInstanceOf(PromoDraft.NameSelection.class,
                draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Возврат с наград ведёт к сроку")
    void backFromRewardsReturnsToExpiry() throws Exception {
        CommandOutcome outcome = input(toReward(), "назад");

        Assertions.assertTrue(message(outcome).contains("дату"));
        Assertions.assertInstanceOf(PromoDraft.LimitSelection.class,
                draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Возврат с подтверждения ведёт к наградам")
    void backFromConfirmationReturnsToRewards() throws Exception {
        CommandOutcome outcome = input(toConfirmation(), "назад");

        Assertions.assertTrue(message(outcome).contains("награду"));
        Assertions.assertInstanceOf(PromoDraft.RewardsSelection.class,
                draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Не даёт завершить без наград")
    void requiresAtLeastOneReward() throws Exception {
        ActiveCommand active = toReward();

        CommandOutcome outcome = input(active, "готово");

        Assertions.assertEquals("Добавьте хотя бы одну награду.", message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Сообщает о неизвестном герое в награде")
    void rejectsUnknownHeroReward() throws Exception {
        ActiveCommand active = toReward();

        CommandOutcome outcome = input(active, "hero:999");

        Assertions.assertEquals("Герой не найден: 999", message(outcome));
        Assertions.assertTrue(outcome.next().isPresent());
    }

    @Test
    @DisplayName("Отмена на подтверждении удаляет черновик")
    void cancelsOnConfirmation() throws Exception {
        ActiveCommand active = toConfirmation();

        CommandOutcome outcome = input(active, "нет");

        Assertions.assertTrue(outcome.next().isEmpty());
        Assertions.assertEquals("Действие отменено.", message(outcome));
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Отмена активного сценария удаляет черновик")
    void cancelActiveCommandRemovesDraft() throws Exception {
        ActiveCommand active = startAsAdmin();

        CommandOutcome outcome = active.cancel(context(ADMIN_ID));

        Assertions.assertEquals("Действие отменено.", message(outcome));
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> draftService.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Переход к другой команде удаляет черновик и сообщает об отмене")
    void switchAwayRemovesDraftAndReportsCancellation() throws Exception {
        ActiveCommand active = startAsAdmin();

        CommandOutcome outcome = active.switchAway(context(ADMIN_ID));

        Assertions.assertEquals("Действие отменено.", message(outcome));
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> draftService.get(ADMIN_ID));
    }

    private ActiveCommand startAsAdmin() throws Exception {
        CommandStart start = command.start(context(ADMIN_ID), List.of());
        Assertions.assertEquals(
                "Введите код промокода (4-32 символа: A-Z, 0-9, _).", message(start));
        return start.activeCommand().orElseThrow();
    }

    private ActiveCommand toLimit() throws Exception {
        return next(startAsAdmin(), CODE);
    }

    private ActiveCommand toExpiry() throws Exception {
        return next(toLimit(), "5");
    }

    private ActiveCommand toReward() throws Exception {
        return next(toExpiry(), "2030-01-01");
    }

    private ActiveCommand toConfirmation() throws Exception {
        ActiveCommand active = next(toReward(), "gems:100");
        return next(active, "готово");
    }

    private CommandOutcome input(ActiveCommand active, String value) throws Exception {
        return active.handle(context(ADMIN_ID),
                new UserInput(UserInput.Source.MESSAGE, value));
    }

    private CommandOutcome callback(ActiveCommand active, String action) throws Exception {
        String raw = codec.encode(active.token(), action);
        return active.handle(context(ADMIN_ID),
                new UserInput(UserInput.Source.CALLBACK, raw, codec.decode(raw)));
    }

    private ActiveCommand next(ActiveCommand active, String value) throws Exception {
        return next(input(active, value));
    }

    private ActiveCommand next(CommandOutcome outcome) {
        return outcome.next().orElseThrow();
    }

    private CommandContext context(long userId) {
        return new CommandContext(userId, CHAT_ID, "Admin");
    }

    private String message(CommandOutcome outcome) {
        return outcome.effects().getFirst().message().text();
    }

    private String message(CommandStart start) {
        return start.effects().getFirst().message().text();
    }

    private void createExistingPromo() throws Exception {
        promoService.create(new PromoDraft.Confirmation(
                ADMIN_ID,
                CODE,
                5,
                LocalDate.now(clock).plusDays(1),
                new NonEmptyList<>(List.of(new PromoReward.Gems(10)))));
    }
}
