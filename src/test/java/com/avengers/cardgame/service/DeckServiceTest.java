package com.avengers.cardgame.service;

import com.avengers.cardgame.exception.InvalidDeckSlotException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.fakes.InMemoryDeckRepository;
import com.avengers.cardgame.fakes.InMemoryMarketRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.model.UserCard;
import com.avengers.cardgame.service.impl.DeckServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Тесты для {@link DeckServiceImpl}.
 */
class DeckServiceTest {

    private static final long USER_ID = 1L;
    private static final long HERO_ID = 10L;
    private static final long SECOND_HERO_ID = 11L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private InMemoryUserRepository users;
    private InMemoryUserCardRepository cards;
    private InMemoryMarketRepository market;
    private DeckService service;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        cards = new InMemoryUserCardRepository(users);
        market = new InMemoryMarketRepository(users, cards);
        InMemoryDeckRepository decks = new InMemoryDeckRepository(users, cards, market);
        service = new DeckServiceImpl(decks, cards);
    }

    @Test
    @DisplayName("Возвращает пустую колоду новому игроку")
    void returnsEmptyDeck() throws Exception {
        registerUser();

        Deck deck = service.getDeck(USER_ID);

        Assertions.assertFalse(deck.isComplete());
        Assertions.assertEquals(0, deck.filledSlots());
    }

    @Test
    @DisplayName("Ставит и очищает слот колоды")
    void setsAndClearsSlot() throws Exception {
        registerUser();
        cards.addCard(USER_ID, HERO_ID);

        Deck withHero = service.setSlot(USER_ID, 1, HERO_ID);
        Assertions.assertEquals(HERO_ID, withHero.heroIdAt(1).orElseThrow());

        Deck cleared = service.clearSlot(USER_ID, 1);
        Assertions.assertTrue(cleared.heroIdAt(1).isEmpty());
    }

    @Test
    @DisplayName("Не даёт использовать слот вне диапазона 1–3")
    void rejectsInvalidSlot() throws Exception {
        registerUser();

        Assertions.assertThrows(InvalidDeckSlotException.class,
                () -> service.setSlot(USER_ID, 0, HERO_ID));
        Assertions.assertThrows(InvalidDeckSlotException.class,
                () -> service.clearSlot(USER_ID, 4));
    }

    @Test
    @DisplayName("Не даёт создать колоду несуществующему игроку")
    void rejectsMissingUser() {
        Assertions.assertThrows(UserNotFoundException.class,
                () -> service.setSlot(USER_ID, 1, HERO_ID));
        Assertions.assertThrows(UserNotFoundException.class,
                () -> service.clearSlot(USER_ID, 1));
    }

    @Test
    @DisplayName("Не даёт занять одну копию двумя слотами")
    void rejectsCardWithoutFreeCopy() throws Exception {
        registerUser();
        cards.addCard(USER_ID, HERO_ID);
        service.setSlot(USER_ID, 1, HERO_ID);

        Assertions.assertThrows(NotEnoughCardsException.class,
                () -> service.setSlot(USER_ID, 2, HERO_ID));

        service.clearSlot(USER_ID, 1);
        Deck updated = service.setSlot(USER_ID, 2, HERO_ID);
        Assertions.assertEquals(HERO_ID, updated.heroIdAt(2).orElseThrow());
    }

    @Test
    @DisplayName("Позволяет заменить слот тем же героем")
    void allowsReplacingSameHero() throws Exception {
        registerUser();
        cards.addCard(USER_ID, HERO_ID);
        service.setSlot(USER_ID, 1, HERO_ID);

        Deck updated = service.setSlot(USER_ID, 1, HERO_ID);

        Assertions.assertEquals(HERO_ID, updated.heroIdAt(1).orElseThrow());
    }

    @Test
    @DisplayName("Вычитает занятые слотами и выставленные на рынок копии")
    void returnsAvailableCards() throws Exception {
        registerUser();
        cards.addCard(USER_ID, HERO_ID);
        cards.addCard(USER_ID, HERO_ID);
        cards.addCard(USER_ID, HERO_ID);
        cards.addCard(USER_ID, SECOND_HERO_ID);
        service.setSlot(USER_ID, 1, HERO_ID);
        market.createListing(USER_ID, HERO_ID, 100);

        List<UserCard> available = service.getAvailableCards(USER_ID);

        Assertions.assertEquals(1, count(available, HERO_ID));
        Assertions.assertEquals(1, count(available, SECOND_HERO_ID));
    }

    private void registerUser() throws Exception {
        users.save(TestUser.of(
                USER_ID,
                PlayerName.of("Player"),
                null,
                0,
                0,
                0,
                NOW,
                NOW
        ));
    }

    private int count(List<UserCard> cards, long heroId) {
        return cards.stream()
                .filter(card -> card.heroId() == heroId)
                .mapToInt(UserCard::count)
                .sum();
    }
}
