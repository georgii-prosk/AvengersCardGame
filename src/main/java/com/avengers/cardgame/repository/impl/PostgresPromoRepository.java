package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.config.ConnectionFactory;
import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.repository.PromoRepository;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Реализация {@link PromoRepository} на основе JDBC (PostgreSQL).
 */
public class PostgresPromoRepository extends JdbcSupport implements PromoRepository {

    /** SQL-состояние нарушения уникальности. */
    private static final String UNIQUE_VIOLATION_STATE = "23505";

    /** DAO промокодов. */
    private final PromoCodeDao promoCodeDao = new PromoCodeDao();

    /** DAO активаций. */
    private final PromoActivationDao promoActivationDao = new PromoActivationDao();

    /** DAO пользователей. */
    private final UserDao userDao = new UserDao();

    /** DAO карточек пользователей. */
    private final UserCardDao userCardDao = new UserCardDao();

    /**
     * @param connectionFactory фабрика соединений с БД
     */
    public PostgresPromoRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public @NotNull Optional<PromoCode> findByCode(@NotNull String code) {
        try (Connection connection = connectionFactory.getConnection()) {
            return promoCodeDao.findByCode(connection, code);
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding promo code", exception);
        }
    }

    @Override
    public boolean existsByCode(@NotNull String code) {
        try (Connection connection = connectionFactory.getConnection()) {
            return promoCodeDao.findByCode(connection, code).isPresent();
        } catch (SQLException exception) {
            throw new RuntimeException("Error checking promo code", exception);
        }
    }

    @Override
    public @NotNull PromoCode create(@NotNull PromoCode promoCode)
            throws PromoCodeAlreadyExistsException {
        try {
            return inTransaction(connection -> {
                try {
                    return promoCodeDao.insert(connection, promoCode);
                } catch (SQLException exception) {
                    if (UNIQUE_VIOLATION_STATE.equals(exception.getSQLState())) {
                        throw new PromoCodeAlreadyExistsException(promoCode.code());
                    }
                    throw exception;
                }
            });
        } catch (PromoCodeAlreadyExistsException exception) {
            throw exception;
        } catch (AppException exception) {
            throw new IllegalStateException("Unexpected error creating promo code", exception);
        }
    }

    @Override
    public @NotNull List<PromoCode> findAll() {
        try (Connection connection = connectionFactory.getConnection()) {
            return promoCodeDao.findAll(connection);
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding promo codes", exception);
        }
    }

    @Override
    public void setActive(long promoCodeId, boolean active) throws PromoCodeNotFoundException {
        try (Connection connection = connectionFactory.getConnection()) {
            if (!promoCodeDao.setActive(connection, promoCodeId, active)) {
                throw new PromoCodeNotFoundException("id=" + promoCodeId);
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Error updating promo code", exception);
        }
    }

    @Override
    public @NotNull PromoActivationResult activate(
            long promoCodeId,
            long userId,
            @NotNull List<PromoReward> grantedRewards,
            @NotNull LocalDateTime activatedAt
    ) throws PromoCodeNotFoundException, PromoCodeUnavailableException,
            PromoAlreadyActivatedException, InvalidPromoException, UserNotFoundException {
        try {
            return inTransaction(connection -> activateInTransaction(
                    connection, promoCodeId, userId, grantedRewards, activatedAt));
        } catch (PromoCodeNotFoundException | PromoCodeUnavailableException
                 | PromoAlreadyActivatedException | InvalidPromoException
                 | UserNotFoundException exception) {
            throw exception;
        } catch (AppException exception) {
            throw new IllegalStateException("Unexpected error activating promo code", exception);
        }
    }

    /**
     * Выполняет активацию промокода в транзакции.
     *
     * @param connection     соединение с БД
     * @param promoCodeId    идентификатор промокода
     * @param userId         идентификатор пользователя
     * @param grantedRewards фактически выданные награды
     * @param activatedAt    момент активации
     * @return результат активации
     * @throws AppException при доменной ошибке
     * @throws SQLException при ошибке БД
     */
    private PromoActivationResult activateInTransaction(
            Connection connection,
            long promoCodeId,
            long userId,
            List<PromoReward> grantedRewards,
            LocalDateTime activatedAt
    ) throws AppException, SQLException {
        Objects.requireNonNull(grantedRewards, "Granted rewards must not be null");
        Objects.requireNonNull(activatedAt, "Activated at must not be null");

        PromoCode promoCode = promoCodeDao.findByIdForUpdate(connection, promoCodeId)
                .orElseThrow(() -> new PromoCodeNotFoundException("id=" + promoCodeId));
        if (!promoCode.active()) {
            throw new PromoCodeUnavailableException(
                    promoCode.code(), PromoCodeUnavailableException.Reason.INACTIVE);
        }
        if (promoCode.expiresOn() != null
                && activatedAt.toLocalDate().isAfter(promoCode.expiresOn())) {
            throw new PromoCodeUnavailableException(
                    promoCode.code(), PromoCodeUnavailableException.Reason.EXPIRED);
        }
        if (promoActivationDao.exists(connection, promoCodeId, userId)) {
            throw new PromoAlreadyActivatedException(userId, promoCode.code());
        }
        if (promoCode.activationLimit() != 0
                && promoCode.activationCount() >= promoCode.activationLimit()) {
            throw new PromoCodeUnavailableException(
                    promoCode.code(), PromoCodeUnavailableException.Reason.EXHAUSTED);
        }
        if (grantedRewards.isEmpty()) {
            throw new InvalidPromoException("Granted rewards must not be empty");
        }
        for (PromoReward reward : grantedRewards) {
            if (reward instanceof PromoReward.RarityReward) {
                throw new InvalidPromoException(
                        "Granted rewards must not contain rarity rewards");
            }
        }
        if (userDao.findById(connection, userId).isEmpty()) {
            throw new UserNotFoundException(userId);
        }

        try {
            promoActivationDao.insert(
                    connection, promoCodeId, userId, grantedRewards, activatedAt);
        } catch (SQLException exception) {
            if (UNIQUE_VIOLATION_STATE.equals(exception.getSQLState())) {
                throw new PromoAlreadyActivatedException(userId, promoCode.code());
            }
            throw exception;
        }

        for (PromoReward reward : grantedRewards) {
            switch (reward) {
                case PromoReward.Gems gems -> {
                    if (!userDao.addBalance(connection, userId, gems.amount())) {
                        throw new UserNotFoundException(userId);
                    }
                }
                case PromoReward.Shards shards -> {
                    if (userDao.addShards(connection, userId, shards.amount()).isEmpty()) {
                        throw new UserNotFoundException(userId);
                    }
                }
                case PromoReward.HeroReward heroReward ->
                        userCardDao.addCard(connection, userId, heroReward.hero().id());
                case PromoReward.RarityReward ignored -> throw new InvalidPromoException(
                        "Granted rewards must not contain rarity rewards");
            }
        }

        int balance = userDao.findBalance(connection, userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        int shards = userDao.findShards(connection, userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return new PromoActivationResult(
                promoCode.code(), grantedRewards, balance, shards);
    }
}
