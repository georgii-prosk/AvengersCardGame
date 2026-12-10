package com.avengers.cardgame.fakes;

import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.model.TestUser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Тесты для {@link InMemoryPromoRepository}.
 */
class InMemoryPromoRepositoryTest {

    private static final long USER_ID = 1L;
    private static final long SECOND_USER_ID = 2L;
    private static final long HERO_ID = 10L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private InMemoryUserRepository users;
    private InMemoryUserCardRepository cards;
    private InMemoryPromoRepository repository;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        cards = new InMemoryUserCardRepository(users);
        repository = new InMemoryPromoRepository(users, cards);
    }

    @Test
    @DisplayName("Создаёт промокод и находит его по коду")
    void createsAndFindsByCode() throws Exception {
        PromoCode created = createCode("PROMO", 10, null, true);

        Assertions.assertTrue(created.id() > 0);
        Assertions.assertEquals(0, created.activationCount());
        Assertions.assertEquals(created, repository.findByCode("PROMO").orElseThrow());
        Assertions.assertTrue(repository.existsByCode("PROMO"));
    }

    @Test
    @DisplayName("Не даёт создать промокод с существующим кодом")
    void rejectsDuplicateCode() throws Exception {
        createCode("PROMO", 10, null, true);

        Assertions.assertThrows(PromoCodeAlreadyExistsException.class,
                () -> createCode("PROMO", 10, null, true));
    }

    @Test
    @DisplayName("Возвращает все промокоды")
    void returnsAllPromoCodes() throws Exception {
        createCode("FIRST", 10, null, true);
        createCode("SECOND", 20, null, true);

        List<String> codes = repository.findAll().stream()
                .map(PromoCode::code)
                .toList();

        Assertions.assertEquals(List.of("FIRST", "SECOND"), codes);
    }

    @Test
    @DisplayName("Включает и отключает промокод")
    void togglesActive() throws Exception {
        PromoCode created = createCode("PROMO", 10, null, true);

        repository.setActive(created.id(), false);

        Assertions.assertFalse(repository.findByCode("PROMO").orElseThrow().active());
        Assertions.assertThrows(PromoCodeNotFoundException.class,
                () -> repository.setActive(999L, true));
    }

    @Test
    @DisplayName("Активирует промокод и выдаёт награды")
    void activatesAndGrantsRewards() throws Exception {
        registerUser(USER_ID, 10, 5);
        PromoCode created = createCode("PROMO", 0, null, true);
        List<PromoReward> granted = List.of(
                new PromoReward.Gems(100),
                new PromoReward.Shards(20),
                new PromoReward.HeroReward(hero()));

        PromoActivationResult result =
                repository.activate(created.id(), USER_ID, granted, NOW);

        Assertions.assertEquals("PROMO", result.code());
        Assertions.assertEquals(110, result.balance());
        Assertions.assertEquals(25, result.shards());
        Assertions.assertEquals(1, cards.countByUserIdAndHeroId(USER_ID, HERO_ID));
        Assertions.assertEquals(1, repository.activationCount(created.id()));
        Assertions.assertTrue(repository.isActivated(created.id(), USER_ID));
        Assertions.assertEquals(1,
                repository.findByCode("PROMO").orElseThrow().activationCount());
    }

    @Test
    @DisplayName("Не даёт активировать промокод повторно")
    void rejectsDuplicateActivation() throws Exception {
        registerUser(USER_ID, 0, 0);
        PromoCode created = createCode("PROMO", 0, null, true);
        List<PromoReward> granted = List.of(new PromoReward.Gems(10));
        repository.activate(created.id(), USER_ID, granted, NOW);

        Assertions.assertThrows(PromoAlreadyActivatedException.class,
                () -> repository.activate(created.id(), USER_ID, granted, NOW));
        Assertions.assertEquals(10, users.findBalance(USER_ID).orElseThrow());
    }

    @Test
    @DisplayName("Не даёт активировать отключённый промокод")
    void rejectsInactiveCode() throws Exception {
        registerUser(USER_ID, 0, 0);
        PromoCode created = createCode("PROMO", 0, null, false);

        PromoCodeUnavailableException exception = Assertions.assertThrows(
                PromoCodeUnavailableException.class,
                () -> repository.activate(created.id(), USER_ID,
                        List.of(new PromoReward.Gems(10)), NOW));

        Assertions.assertEquals(
                PromoCodeUnavailableException.Reason.INACTIVE, exception.reason());
        Assertions.assertEquals(0, repository.activationCount(created.id()));
    }

    @Test
    @DisplayName("Не даёт активировать просроченный промокод")
    void rejectsExpiredCode() throws Exception {
        registerUser(USER_ID, 0, 0);
        PromoCode created = createCode("PROMO", 0,
                NOW.toLocalDate().minusDays(1), true);

        PromoCodeUnavailableException exception = Assertions.assertThrows(
                PromoCodeUnavailableException.class,
                () -> repository.activate(created.id(), USER_ID,
                        List.of(new PromoReward.Gems(10)), NOW));

        Assertions.assertEquals(
                PromoCodeUnavailableException.Reason.EXPIRED, exception.reason());
    }

    @Test
    @DisplayName("Не даёт превысить лимит активаций")
    void rejectsExhaustedCode() throws Exception {
        registerUser(USER_ID, 0, 0);
        registerUser(SECOND_USER_ID, 0, 0);
        PromoCode created = createCode("PROMO", 1, null, true);
        repository.activate(created.id(), USER_ID,
                List.of(new PromoReward.Gems(10)), NOW);

        PromoCodeUnavailableException exception = Assertions.assertThrows(
                PromoCodeUnavailableException.class,
                () -> repository.activate(created.id(), SECOND_USER_ID,
                        List.of(new PromoReward.Gems(10)), NOW));

        Assertions.assertEquals(
                PromoCodeUnavailableException.Reason.EXHAUSTED, exception.reason());
        Assertions.assertEquals(1, repository.activationCount(created.id()));
    }

    @Test
    @DisplayName("Не даёт активировать промокод несуществующим пользователем")
    void rejectsUnknownUser() throws Exception {
        PromoCode created = createCode("PROMO", 0, null, true);

        Assertions.assertThrows(UserNotFoundException.class,
                () -> repository.activate(created.id(), USER_ID,
                        List.of(new PromoReward.Gems(10)), NOW));
        Assertions.assertEquals(0, repository.activationCount(created.id()));
    }

    @Test
    @DisplayName("Не выдаёт награды при RarityReward")
    void rejectsRarityReward() throws Exception {
        registerUser(USER_ID, 5, 0);
        PromoCode created = createCode("PROMO", 0, null, true);

        Assertions.assertThrows(InvalidPromoException.class,
                () -> repository.activate(created.id(), USER_ID,
                        List.of(new PromoReward.Gems(100),
                                new PromoReward.RarityReward(HeroRarity.EPIC)),
                        NOW));

        Assertions.assertEquals(5, users.findBalance(USER_ID).orElseThrow());
        Assertions.assertEquals(0, repository.activationCount(created.id()));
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

    private PromoCode createCode(String code, int limit, LocalDate expiresOn, boolean active)
            throws PromoCodeAlreadyExistsException {
        return repository.create(new PromoCode(
                0L,
                code,
                limit,
                expiresOn,
                active,
                List.of(new PromoReward.Gems(1)),
                0
        ));
    }

    private Hero hero() {
        return new Hero(HERO_ID, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");
    }
}
