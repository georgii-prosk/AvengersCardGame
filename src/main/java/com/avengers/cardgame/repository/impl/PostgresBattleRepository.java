package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.config.ConnectionFactory;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.repository.BattleRepository;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Реализация {@link BattleRepository} на основе JDBC (PostgreSQL).
 */
public class PostgresBattleRepository extends JdbcSupport implements BattleRepository {

    private final PlayerBattleStateDao stateDao = new PlayerBattleStateDao();
    private final UserDao userDao = new UserDao();

    /**
     * @param connectionFactory фабрика соединений с БД
     */
    public PostgresBattleRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    /**
     * Возвращает боевое состояние игрока на указанные сутки.
     *
     * @param userId        идентификатор игрока
     * @param initialRating рейтинг нового игрока
     * @param battleDay     текущие игровые сутки
     * @return боевое состояние
     */
    @Override
    public @NotNull PlayerBattleState getState(long userId, int initialRating,
                                               @NotNull LocalDate battleDay) {
        try (Connection connection = connectionFactory.getConnection()) {
            return stateDao.findState(connection, userId)
                    .map(state -> stateForDay(state, battleDay))
                    .orElseGet(() -> emptyState(userId, initialRating, battleDay));
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding battle state", exception);
        }
    }

    /**
     * Возвращает соперников с полной колодой, кроме указанного игрока.
     *
     * @param userId        идентификатор исключаемого игрока
     * @param initialRating рейтинг игроков без боёв
     * @return соперники по убыванию рейтинга
     */
    @Override
    public @NotNull List<BattleOpponent> findOpponents(long userId, int initialRating) {
        try (Connection connection = connectionFactory.getConnection()) {
            return stateDao.findOpponents(connection, userId, initialRating);
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding battle opponents", exception);
        }
    }

    /**
     * Возвращает верхнюю часть рейтинговой таблицы.
     *
     * @param limit         количество мест
     * @param initialRating рейтинг игроков без боёв
     * @return игроки с уникальными местами от 1
     */
    @Override
    public @NotNull List<TopPlayer> findTop(int limit, int initialRating) {
        try (Connection connection = connectionFactory.getConnection()) {
            return stateDao.findTop(connection, limit, initialRating);
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding battle top", exception);
        }
    }

    /**
     * Возвращает место игрока в рейтинговой таблице.
     *
     * @param userId        идентификатор игрока
     * @param initialRating рейтинг игрока без боёв
     * @return место игрока
     * @throws UserNotFoundException если пользователь не найден
     */
    @Override
    public @NotNull TopPlayer findPlayerPlace(long userId, int initialRating)
            throws UserNotFoundException {
        try (Connection connection = connectionFactory.getConnection()) {
            return stateDao.findPlayerPlace(connection, userId, initialRating)
                    .orElseThrow(() -> new UserNotFoundException(userId));
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding player place", exception);
        }
    }

    /**
     * Применяет итог PvP-боя к обоим игрокам одной транзакцией.
     *
     * @param settlement итог боя
     * @throws UserNotFoundException если один из игроков не найден
     */
    @Override
    public void apply(@NotNull PvpSettlement settlement) throws UserNotFoundException {
        boolean attackerWon = settlement.attackerWon();
        applyChanges(List.of(
                new BattlePlayerChange(
                        settlement.attackerId(),
                        settlement.attackerRewards().gems(),
                        settlement.attackerRewards().ratingDelta(),
                        attackerWon ? 1 : 0,
                        attackerWon ? 0 : 1,
                        settlement.countsTowardDailyLimit() ? 1 : 0,
                        0),
                new BattlePlayerChange(
                        settlement.defenderId(),
                        settlement.defenderRewards().gems(),
                        settlement.defenderRewards().ratingDelta(),
                        attackerWon ? 0 : 1,
                        attackerWon ? 1 : 0,
                        0,
                        0)
        ), settlement.battleDay(), settlement.initialRating());
    }

    /**
     * Применяет итог боя с ботом к игроку одной транзакцией.
     *
     * @param settlement итог боя
     * @throws UserNotFoundException если игрок не найден
     */
    @Override
    public void apply(@NotNull BotBattleSettlement settlement) throws UserNotFoundException {
        boolean rewardedWin = settlement.playerWon() && settlement.rewards().gems() > 0;
        applyChanges(List.of(
                new BattlePlayerChange(
                        settlement.userId(),
                        settlement.rewards().gems(),
                        0,
                        0,
                        0,
                        0,
                        rewardedWin ? 1 : 0)
        ), settlement.battleDay(), settlement.initialRating());
    }

    /**
     * Применяет изменения нескольких игроков в одной транзакции.
     * <p>
     * Игроки обрабатываются по возрастанию идентификатора, чтобы
     * конкурентные бои не приводили к взаимной блокировке.
     *
     * @param changes       изменения участников боя
     * @param battleDay     игровые сутки боя
     * @param initialRating рейтинг для создаваемых записей
     * @throws UserNotFoundException если один из игроков не найден
     */
    private void applyChanges(List<BattlePlayerChange> changes, LocalDate battleDay,
                              int initialRating) throws UserNotFoundException {
        List<BattlePlayerChange> ordered = changes.stream()
                .sorted(Comparator.comparingLong(BattlePlayerChange::userId))
                .toList();
        try {
            inTransaction(connection -> {
                Date day = Date.valueOf(battleDay);
                for (BattlePlayerChange change : ordered) {
                    ensureUser(connection, change.userId());
                }
                for (BattlePlayerChange change : ordered) {
                    stateDao.insertIfAbsent(connection, change.userId(), initialRating, day);
                }
                for (BattlePlayerChange change : ordered) {
                    stateDao.lockState(connection, change.userId());
                }
                for (BattlePlayerChange change : ordered) {
                    addBalance(connection, change.userId(), change.gems());
                }
                for (BattlePlayerChange change : ordered) {
                    stateDao.applyChange(connection, change, day);
                }
                return null;
            });
        } catch (UserNotFoundException exception) {
            throw exception;
        } catch (AppException exception) {
            throw new IllegalStateException("Unexpected error applying battle settlement", exception);
        }
    }

    /**
     * Проверяет, что пользователь существует.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор пользователя
     * @throws SQLException          при ошибке запроса
     * @throws UserNotFoundException если пользователь не найден
     */
    private void ensureUser(Connection connection, long userId)
            throws SQLException, UserNotFoundException {
        if (userDao.findById(connection, userId).isEmpty()) {
            throw new UserNotFoundException(userId);
        }
    }

    /**
     * Начисляет валюту игроку, если она положительная.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @param gems       сумма начисления
     * @throws SQLException при ошибке запроса
     */
    private void addBalance(Connection connection, long userId, int gems) throws SQLException {
        if (gems > 0) {
            userDao.addBalance(connection, userId, gems);
        }
    }

    /**
     * Приводит сохранённое состояние к указанным игровым суткам.
     *
     * @param state     сохранённое состояние
     * @param battleDay текущие игровые сутки
     * @return состояние с суточными счётчиками для указанного дня
     */
    private PlayerBattleState stateForDay(PlayerBattleState state, LocalDate battleDay) {
        if (state.battleDay().equals(battleDay)) {
            return state;
        }
        return new PlayerBattleState(
                state.userId(),
                state.rating(),
                state.wins(),
                state.losses(),
                battleDay,
                0,
                0
        );
    }

    /**
     * Создаёт состояние игрока без боёв.
     *
     * @param userId        идентификатор игрока
     * @param initialRating начальный рейтинг
     * @param battleDay     текущие игровые сутки
     * @return состояние с нулевыми счётчиками
     */
    private PlayerBattleState emptyState(long userId, int initialRating, LocalDate battleDay) {
        return new PlayerBattleState(userId, initialRating, 0, 0, battleDay, 0, 0);
    }
}
