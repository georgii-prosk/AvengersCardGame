package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.exception.InvalidDeckSlotException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.UserCard;
import com.avengers.cardgame.repository.DeckRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.service.DeckService;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Реализация {@link DeckService}.
 */
public class DeckServiceImpl implements DeckService {

    private final DeckRepository deckRepository;
    private final UserCardRepository userCardRepository;

    /**
     * @param deckRepository     репозиторий колод
     * @param userCardRepository репозиторий карточек пользователей
     */
    public DeckServiceImpl(
            DeckRepository deckRepository,
            UserCardRepository userCardRepository
    ) {
        this.deckRepository = Objects.requireNonNull(deckRepository,
                "Deck repository must not be null");
        this.userCardRepository = Objects.requireNonNull(userCardRepository,
                "User card repository must not be null");
    }

    @Override
    public @NotNull Deck getDeck(long userId) {
        return deckRepository.findByUserId(userId);
    }

    @Override
    public @NotNull Deck setSlot(long userId, int slot, long heroId)
            throws InvalidDeckSlotException, NotEnoughCardsException, UserNotFoundException {
        validateSlot(slot);
        return deckRepository.setSlot(userId, slot, heroId);
    }

    @Override
    public @NotNull Deck clearSlot(long userId, int slot)
            throws InvalidDeckSlotException, UserNotFoundException {
        validateSlot(slot);
        return deckRepository.clearSlot(userId, slot);
    }

    @Override
    public @NotNull List<UserCard> getAvailableCards(long userId) {
        Deck deck = deckRepository.findByUserId(userId);
        Map<Long, Integer> occupied = occupiedSlots(deck);
        List<UserCard> available = new ArrayList<>();
        for (UserCard card : userCardRepository.findByUserId(userId)) {
            // Выставленные на рынок копии уже списаны из user_cards.
            int free = card.count() - occupied.getOrDefault(card.heroId(), 0);
            if (free > 0) {
                available.add(new UserCard(userId, card.heroId(), free));
            }
        }
        return List.copyOf(available);
    }

    private Map<Long, Integer> occupiedSlots(Deck deck) {
        Map<Long, Integer> occupied = new HashMap<>();
        for (Optional<Long> slot : deck.slots()) {
            slot.ifPresent(heroId -> occupied.merge(heroId, 1, Integer::sum));
        }
        return occupied;
    }

    private void validateSlot(int slot) throws InvalidDeckSlotException {
        if (slot < 1 || slot > Deck.SLOT_COUNT) {
            throw new InvalidDeckSlotException(slot);
        }
    }
}
