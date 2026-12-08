package com.avengers.cardgame.fakes;

import com.avengers.cardgame.exception.InvalidDeckSlotException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.repository.DeckRepository;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Репозиторий колод в памяти.
 */
public class InMemoryDeckRepository implements DeckRepository {

    private final Map<Long, Deck> decks = new HashMap<>();
    private final InMemoryUserRepository userRepository;
    private final InMemoryUserCardRepository userCardRepository;
    private final InMemoryMarketRepository marketRepository;

    /**
     * @param userRepository     репозиторий пользователей
     * @param userCardRepository репозиторий карточек
     * @param marketRepository   репозиторий рынка
     */
    public InMemoryDeckRepository(
            InMemoryUserRepository userRepository,
            InMemoryUserCardRepository userCardRepository,
            InMemoryMarketRepository marketRepository
    ) {
        this.userRepository = Objects.requireNonNull(userRepository,
                "User repository must not be null");
        this.userCardRepository = Objects.requireNonNull(userCardRepository,
                "User card repository must not be null");
        this.marketRepository = Objects.requireNonNull(marketRepository,
                "Market repository must not be null");
    }

    @Override
    public @NotNull Deck findByUserId(long userId) {
        synchronized (userRepository) {
            return decks.getOrDefault(userId, Deck.empty(userId));
        }
    }

    @Override
    public @NotNull Deck setSlot(long userId, int slot, long heroId)
            throws InvalidDeckSlotException, NotEnoughCardsException, UserNotFoundException {
        synchronized (userRepository) {
            validateSlot(slot);
            ensureUserExists(userId);
            Deck current = findByUserId(userId);
            int occupiedElsewhere = occupiedSlots(current, heroId, slot);
            int listed = listedCards(userId, heroId);
            int copies = userCardRepository.countByUserIdAndHeroId(userId, heroId);
            if (copies <= occupiedElsewhere + listed) {
                throw new NotEnoughCardsException(heroId, 1, 0);
            }
            Deck updated = withSlot(current, slot, heroId);
            decks.put(userId, updated);
            return updated;
        }
    }

    @Override
    public @NotNull Deck clearSlot(long userId, int slot)
            throws InvalidDeckSlotException, UserNotFoundException {
        synchronized (userRepository) {
            validateSlot(slot);
            ensureUserExists(userId);
            Deck updated = withSlot(findByUserId(userId), slot, null);
            decks.put(userId, updated);
            return updated;
        }
    }

    private int occupiedSlots(Deck deck, long heroId, int excludedSlot) {
        int occupied = 0;
        for (int slot = 1; slot <= Deck.SLOT_COUNT; slot++) {
            if (slot == excludedSlot) {
                continue;
            }
            if (deck.heroIdAt(slot).filter(id -> id == heroId).isPresent()) {
                occupied++;
            }
        }
        return occupied;
    }

    private int listedCards(long userId, long heroId) {
        return (int) marketRepository.findBySeller(userId).stream()
                .map(MarketListing::heroId)
                .filter(id -> id == heroId)
                .count();
    }

    private Deck withSlot(Deck deck, int slot, Long heroId) {
        List<Optional<Long>> slots = new ArrayList<>(deck.slots());
        slots.set(slot - 1, Optional.ofNullable(heroId));
        return new Deck(deck.userId(), slots);
    }

    private void validateSlot(int slot) throws InvalidDeckSlotException {
        if (slot < 1 || slot > Deck.SLOT_COUNT) {
            throw new InvalidDeckSlotException(slot);
        }
    }

    private void ensureUserExists(long userId) throws UserNotFoundException {
        Optional<User> user = userRepository.findByUserId(userId);
        if (user.isEmpty()) {
            throw new UserNotFoundException(userId);
        }
    }
}
