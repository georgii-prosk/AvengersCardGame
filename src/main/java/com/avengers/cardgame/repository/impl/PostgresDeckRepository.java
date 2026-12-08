package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.config.ConnectionFactory;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InvalidDeckSlotException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.repository.DeckRepository;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Реализация {@link DeckRepository} на основе JDBC (PostgreSQL).
 */
public class PostgresDeckRepository extends JdbcSupport implements DeckRepository {

    private final DeckSlotDao deckSlotDao = new DeckSlotDao();
    private final UserCardDao userCardDao = new UserCardDao();
    private final UserDao userDao = new UserDao();

    /**
     * @param connectionFactory фабрика соединений с БД
     */
    public PostgresDeckRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public @NotNull Deck findByUserId(long userId) {
        try (Connection connection = connectionFactory.getConnection()) {
            return deckSlotDao.findByUserId(connection, userId);
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding deck", exception);
        }
    }

    @Override
    public @NotNull Deck setSlot(long userId, int slot, long heroId)
            throws InvalidDeckSlotException, NotEnoughCardsException, UserNotFoundException {
        validateSlot(slot);
        try {
            return inTransaction(connection -> {
                if (userDao.findById(connection, userId).isEmpty()) {
                    throw new UserNotFoundException(userId);
                }
                int otherSlots = deckSlotDao.countOtherSlots(connection, userId, heroId, slot);
                int copies = userCardDao.countCards(connection, userId, heroId);
                // Выставленные на рынок копии уже списаны из user_cards.
                if (copies <= otherSlots) {
                    throw new NotEnoughCardsException(heroId, 1, 0);
                }
                deckSlotDao.setSlot(connection, userId, slot, heroId);
                return deckSlotDao.findByUserId(connection, userId);
            });
        } catch (InvalidDeckSlotException | NotEnoughCardsException
                 | UserNotFoundException exception) {
            throw exception;
        } catch (AppException exception) {
            throw new IllegalStateException("Unexpected error setting deck slot", exception);
        }
    }

    @Override
    public @NotNull Deck clearSlot(long userId, int slot)
            throws InvalidDeckSlotException, UserNotFoundException {
        validateSlot(slot);
        try {
            return inTransaction(connection -> {
                if (userDao.findById(connection, userId).isEmpty()) {
                    throw new UserNotFoundException(userId);
                }
                deckSlotDao.deleteSlot(connection, userId, slot);
                return deckSlotDao.findByUserId(connection, userId);
            });
        } catch (InvalidDeckSlotException | UserNotFoundException exception) {
            throw exception;
        } catch (AppException exception) {
            throw new IllegalStateException("Unexpected error clearing deck slot", exception);
        }
    }

    private void validateSlot(int slot) throws InvalidDeckSlotException {
        if (slot < 1 || slot > Deck.SLOT_COUNT) {
            throw new InvalidDeckSlotException(slot);
        }
    }
}
