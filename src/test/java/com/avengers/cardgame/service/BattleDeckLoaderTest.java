package com.avengers.cardgame.service;

import com.avengers.cardgame.exception.DeckIncompleteException;
import com.avengers.cardgame.exception.OpponentUnavailableException;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.UserCard;
import com.avengers.cardgame.service.impl.BattleDeckLoader;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Тесты для {@link BattleDeckLoader}.
 */
class BattleDeckLoaderTest {

    private static final long USER_ID = 1L;
    private static final long FIRST_ID = 1L;
    private static final long SECOND_ID = 2L;
    private static final long THIRD_ID = 3L;

    private FakeDeckService deckService;
    private BattleDeckLoader loader;

    @BeforeEach
    void setUp() {
        InMemoryHeroRepository heroes = new InMemoryHeroRepository();
        heroes.save(new Hero(FIRST_ID, "First", HeroRarity.COMMON, 1, 1, 1, ""));
        heroes.save(new Hero(SECOND_ID, "Second", HeroRarity.COMMON, 1, 1, 1, ""));
        heroes.save(new Hero(THIRD_ID, "Third", HeroRarity.COMMON, 1, 1, 1, ""));
        deckService = new FakeDeckService();
        loader = new BattleDeckLoader(deckService, heroes);
    }

    @Test
    @DisplayName("Загружает полную колоду атакующего")
    void loadsAttackerDeck() throws Exception {
        completeDeck();

        List<Hero> deck = loader.attackerDeck(USER_ID);

        Assertions.assertEquals(List.of(FIRST_ID, SECOND_ID, THIRD_ID),
                deck.stream().map(Hero::id).toList());
    }

    @Test
    @DisplayName("Не даёт атаковать с неполной колодой")
    void rejectsIncompleteAttackerDeck() {
        deckService.decks.put(USER_ID, new Deck(USER_ID, List.of(
                Optional.of(FIRST_ID), Optional.empty(), Optional.of(THIRD_ID))));

        Assertions.assertThrows(DeckIncompleteException.class,
                () -> loader.attackerDeck(USER_ID));
        Assertions.assertThrows(DeckIncompleteException.class,
                () -> loader.ensureComplete(USER_ID));
    }

    @Test
    @DisplayName("Считает соперника без полной колоды недоступным")
    void rejectsIncompleteDefenderDeck() {
        deckService.decks.put(USER_ID, new Deck(USER_ID, List.of(
                Optional.of(FIRST_ID), Optional.empty(), Optional.of(THIRD_ID))));

        Assertions.assertThrows(OpponentUnavailableException.class,
                () -> loader.defenderDeck(USER_ID));
    }

    @Test
    @DisplayName("Считает соперника с пропавшим героем недоступным")
    void rejectsDefenderDeckWithMissingHero() {
        deckService.decks.put(USER_ID, new Deck(USER_ID, List.of(
                Optional.of(FIRST_ID), Optional.of(SECOND_ID), Optional.of(99L))));

        Assertions.assertThrows(OpponentUnavailableException.class,
                () -> loader.defenderDeck(USER_ID));
        Assertions.assertThrows(DeckIncompleteException.class,
                () -> loader.attackerDeck(USER_ID));
    }

    @Test
    @DisplayName("Проверяет наличие полной колоды")
    void acceptsCompleteDeck() {
        completeDeck();

        Assertions.assertDoesNotThrow(() -> loader.ensureComplete(USER_ID));
    }

    private void completeDeck() {
        deckService.decks.put(USER_ID, new Deck(USER_ID, List.of(
                Optional.of(FIRST_ID), Optional.of(SECOND_ID), Optional.of(THIRD_ID))));
    }

    private static final class FakeDeckService implements DeckService {

        private final Map<Long, Deck> decks = new HashMap<>();

        @Override
        public @NotNull Deck getDeck(long userId) {
            return decks.getOrDefault(userId, Deck.empty(userId));
        }

        @Override
        public @NotNull Deck setSlot(long userId, int slot, long heroId) {
            throw new UnsupportedOperationException("Not used in deck loader tests");
        }

        @Override
        public @NotNull Deck clearSlot(long userId, int slot) {
            throw new UnsupportedOperationException("Not used in deck loader tests");
        }

        @Override
        public @NotNull List<UserCard> getAvailableCards(long userId) {
            throw new UnsupportedOperationException("Not used in deck loader tests");
        }
    }
}
