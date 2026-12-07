package com.avengers.cardgame.service;

import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.fakes.FakeHeroService;
import com.avengers.cardgame.fakes.InMemoryPromoRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.NonEmptyList;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.model.TestUser;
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
 * Тесты для {@link PromoServiceImpl}.
 */
class PromoServiceTest {

    private static final long ADMIN_ID = 1L;
    private static final long USER_ID = 1L;
    private static final long SECOND_USER_ID = 2L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);
    private static final LocalDate EXPIRES_ON = LocalDate.of(2030, 1, 1);

    private final Hero commonHero =
            new Hero(10L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");
    private final Hero epicHero =
            new Hero(11L, "Iron Man", HeroRarity.EPIC, 80, 90, 50, "e");

    private InMemoryUserRepository users;
    private InMemoryUserCardRepository cards;
    private InMemoryPromoRepository promoRepository;
    private Clock clock;
    private PromoService service;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        cards = new InMemoryUserCardRepository(users);
        promoRepository = new InMemoryPromoRepository(users, cards);
        clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        service = new PromoServiceImpl(
                promoRepository,
                new FakeHeroService(List.of(commonHero, epicHero)),
                clock
        );
    }

    @Test
    @DisplayName("Создаёт промокод из подтверждённого черновика")
    void createsPromoCode() throws Exception {
        PromoCode created = service.create(confirmation(
                "promo", 5, EXPIRES_ON, new PromoReward.Gems(100)));

        Assertions.assertEquals("PROMO", created.code());
        Assertions.assertTrue(created.id() > 0);
        Assertions.assertEquals(5, created.activationLimit());
        Assertions.assertEquals(EXPIRES_ON, created.expiresOn());
        Assertions.assertTrue(created.active());
        Assertions.assertEquals(0, created.activationCount());
        Assertions.assertEquals(created, promoRepository.findByCode("PROMO").orElseThrow());
    }

    @Test
    @DisplayName("Не создаёт промокод из неподтверждённого черновика")
    void rejectsUnconfirmedDraft() {
        Assertions.assertThrows(InvalidPromoException.class,
                () -> service.create(new PromoDraft.NameSelection(ADMIN_ID, "PROMO")));
    }

    @Test
    @DisplayName("Не создаёт промокод с неверным кодом")
    void rejectsInvalidCodeOnCreate() {
        Assertions.assertThrows(InvalidPromoException.class,
                () -> service.create(confirmation(
                        "BAD-CODE", 5, EXPIRES_ON, new PromoReward.Gems(100))));
    }

    @Test
    @DisplayName("Не создаёт промокод с существующим кодом")
    void rejectsDuplicateCode() throws Exception {
        service.create(confirmation("PROMO", 5, EXPIRES_ON, new PromoReward.Gems(100)));

        PromoCodeAlreadyExistsException exception = Assertions.assertThrows(
                PromoCodeAlreadyExistsException.class,
                () -> service.create(confirmation(
                        "PROMO", 5, EXPIRES_ON, new PromoReward.Gems(100))));

        Assertions.assertEquals("PROMO", exception.code());
    }

    @Test
    @DisplayName("Возвращает все промокоды")
    void listsPromoCodes() throws Exception {
        service.create(confirmation("FIRST", 5, EXPIRES_ON, new PromoReward.Gems(100)));
        service.create(confirmation("SECOND", 5, EXPIRES_ON, new PromoReward.Gems(100)));

        List<String> codes = service.list().stream()
                .map(PromoCode::code)
                .toList();

        Assertions.assertEquals(List.of("FIRST", "SECOND"), codes);
    }

    @Test
    @DisplayName("Включает и отключает промокод")
    void togglesActive() throws Exception {
        service.create(confirmation("PROMO", 5, EXPIRES_ON, new PromoReward.Gems(100)));

        service.setActive("promo", false);

        Assertions.assertFalse(promoRepository.findByCode("PROMO").orElseThrow().active());
        PromoCodeNotFoundException exception = Assertions.assertThrows(
                PromoCodeNotFoundException.class,
                () -> service.setActive("MISSING", true));

        Assertions.assertEquals("MISSING", exception.code());
    }

    @Test
    @DisplayName("Проверяет существование промокода")
    void checksExistence() throws Exception {
        service.create(confirmation("PROMO", 5, EXPIRES_ON, new PromoReward.Gems(100)));

        Assertions.assertTrue(service.exists("promo"));
        Assertions.assertFalse(service.exists("MISSING"));
    }

    @Test
    @DisplayName("Активирует промокод и выдаёт валюту и кусочки")
    void activatesGemsAndShards() throws Exception {
        registerUser(USER_ID, 10, 5);
        PromoCode created = service.create(confirmation(
                "PROMO", 0, EXPIRES_ON,
                new PromoReward.Gems(100),
                new PromoReward.Shards(20)));

        PromoActivationResult result = service.activate(USER_ID, "promo");

        Assertions.assertEquals("PROMO", result.code());
        Assertions.assertEquals(110, result.balance());
        Assertions.assertEquals(25, result.shards());
        Assertions.assertEquals(2, result.grantedRewards().size());
        Assertions.assertEquals(1, promoRepository.activationCount(created.id()));
    }

    @Test
    @DisplayName("Заменяет случайную награду на конкретного героя")
    void resolvesRarityReward() throws Exception {
        registerUser(USER_ID, 0, 0);
        PromoCode created = service.create(confirmation(
                "PROMO", 0, EXPIRES_ON,
                new PromoReward.RarityReward(HeroRarity.EPIC)));

        PromoActivationResult result = service.activate(USER_ID, "PROMO");

        Assertions.assertEquals(
                List.of(new PromoReward.HeroReward(epicHero)),
                result.grantedRewards());
        Assertions.assertEquals(1,
                cards.countByUserIdAndHeroId(USER_ID, epicHero.id()));
        Assertions.assertEquals(1, promoRepository.activationCount(created.id()));
    }

    @Test
    @DisplayName("Не активирует промокод, если героя нужной редкости нет")
    void rejectsMissingRarityReward() throws Exception {
        registerUser(USER_ID, 0, 0);
        PromoService serviceWithoutEpic = new PromoServiceImpl(
                promoRepository,
                new FakeHeroService(List.of(commonHero)),
                clock);
        PromoCode created = serviceWithoutEpic.create(confirmation(
                "PROMO", 0, EXPIRES_ON,
                new PromoReward.RarityReward(HeroRarity.EPIC)));

        Assertions.assertThrows(InvalidPromoException.class,
                () -> serviceWithoutEpic.activate(USER_ID, "PROMO"));
        Assertions.assertEquals(0, promoRepository.activationCount(created.id()));
    }

    @Test
    @DisplayName("Не активирует несуществующий промокод")
    void rejectsUnknownCode() {
        PromoCodeNotFoundException exception = Assertions.assertThrows(
                PromoCodeNotFoundException.class,
                () -> service.activate(USER_ID, "MISSING"));

        Assertions.assertEquals("MISSING", exception.code());
    }

    @Test
    @DisplayName("Не активирует промокод с неверным кодом")
    void rejectsInvalidCodeOnActivate() {
        Assertions.assertThrows(InvalidPromoException.class,
                () -> service.activate(USER_ID, "BAD-CODE"));
    }

    @Test
    @DisplayName("Не активирует отключённый промокод")
    void rejectsInactiveCode() throws Exception {
        registerUser(USER_ID, 0, 0);
        service.create(confirmation("PROMO", 0, EXPIRES_ON, new PromoReward.Gems(10)));
        service.setActive("PROMO", false);

        PromoCodeUnavailableException exception = Assertions.assertThrows(
                PromoCodeUnavailableException.class,
                () -> service.activate(USER_ID, "PROMO"));

        Assertions.assertEquals(
                PromoCodeUnavailableException.Reason.INACTIVE, exception.reason());
        Assertions.assertEquals("PROMO", exception.code());
    }

    @Test
    @DisplayName("Не активирует просроченный промокод")
    void rejectsExpiredCode() throws Exception {
        registerUser(USER_ID, 0, 0);
        service.create(confirmation(
                "PROMO", 0, LocalDate.of(2025, 12, 31), new PromoReward.Gems(10)));

        PromoCodeUnavailableException exception = Assertions.assertThrows(
                PromoCodeUnavailableException.class,
                () -> service.activate(USER_ID, "PROMO"));

        Assertions.assertEquals(
                PromoCodeUnavailableException.Reason.EXPIRED, exception.reason());
        Assertions.assertEquals("PROMO", exception.code());
    }

    @Test
    @DisplayName("Не активирует промокод сверх лимита")
    void rejectsExhaustedCode() throws Exception {
        registerUser(USER_ID, 0, 0);
        registerUser(SECOND_USER_ID, 0, 0);
        PromoCode created = service.create(
                confirmation("PROMO", 1, EXPIRES_ON, new PromoReward.Gems(10)));
        service.activate(USER_ID, "PROMO");

        PromoCodeUnavailableException exception = Assertions.assertThrows(
                PromoCodeUnavailableException.class,
                () -> service.activate(SECOND_USER_ID, "PROMO"));

        Assertions.assertEquals(
                PromoCodeUnavailableException.Reason.EXHAUSTED, exception.reason());
        Assertions.assertEquals("PROMO", exception.code());
        Assertions.assertEquals(1, promoRepository.activationCount(created.id()));
    }

    @Test
    @DisplayName("Не активирует промокод повторно")
    void rejectsDuplicateActivation() throws Exception {
        registerUser(USER_ID, 0, 0);
        service.create(confirmation("PROMO", 0, EXPIRES_ON, new PromoReward.Gems(10)));
        service.activate(USER_ID, "PROMO");

        PromoAlreadyActivatedException exception = Assertions.assertThrows(
                PromoAlreadyActivatedException.class,
                () -> service.activate(USER_ID, "PROMO"));

        Assertions.assertEquals(USER_ID, exception.userId());
        Assertions.assertEquals("PROMO", exception.code());
    }

    @Test
    @DisplayName("При лимите 1 повторная активация остаётся повторной")
    void duplicateActivationTakesPrecedenceOverLimit() throws Exception {
        registerUser(USER_ID, 0, 0);
        service.create(confirmation("PROMO", 1, EXPIRES_ON, new PromoReward.Gems(10)));
        service.activate(USER_ID, "PROMO");

        PromoAlreadyActivatedException exception = Assertions.assertThrows(
                PromoAlreadyActivatedException.class,
                () -> service.activate(USER_ID, "PROMO"));

        Assertions.assertEquals(USER_ID, exception.userId());
        Assertions.assertEquals("PROMO", exception.code());
    }

    @Test
    @DisplayName("Не активирует промокод несуществующим пользователем")
    void rejectsUnknownUser() throws Exception {
        service.create(confirmation("PROMO", 0, EXPIRES_ON, new PromoReward.Gems(10)));

        Assertions.assertThrows(UserNotFoundException.class,
                () -> service.activate(USER_ID, "PROMO"));
    }

    private void registerUser(long userId, int balance, int shards) throws Exception {
        users.save(TestUser.of(
                userId,
                PlayerName.of("Player"),
                null,
                balance,
                shards,
                0,
                NOW,
                NOW
        ));
    }

    private PromoDraft.Confirmation confirmation(
            String code,
            int limit,
            LocalDate expiresOn,
            PromoReward... rewards
    ) {
        return new PromoDraft.Confirmation(
                ADMIN_ID,
                code,
                limit,
                expiresOn,
                new NonEmptyList<>(List.of(rewards))
        );
    }
}
