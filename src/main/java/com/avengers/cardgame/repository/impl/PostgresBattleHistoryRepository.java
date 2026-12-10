package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.config.ConnectionFactory;
import com.avengers.cardgame.model.BattleHistoryEntry;
import com.avengers.cardgame.repository.BattleHistoryRepository;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;

/**
 * Реализация {@link BattleHistoryRepository} на основе JDBC (PostgreSQL).
 */
public class PostgresBattleHistoryRepository implements BattleHistoryRepository {

    private final ConnectionFactory connectionFactory;
    private final BattleHistoryDao historyDao = new BattleHistoryDao();

    /**
     * @param connectionFactory фабрика соединений с БД
     */
    public PostgresBattleHistoryRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void record(@NotNull BattleHistoryEntry entry) {
        try (Connection connection = connectionFactory.getConnection()) {
            historyDao.insert(connection, entry);
        } catch (SQLException exception) {
            throw new RuntimeException("Error recording battle history", exception);
        }
    }

    @Override
    public @NotNull Optional<Instant> findLastBattleAt(long userId) {
        try (Connection connection = connectionFactory.getConnection()) {
            return historyDao.findLastBattleAt(connection, userId);
        } catch (SQLException exception) {
            throw new RuntimeException("Error finding last battle time", exception);
        }
    }

    @Override
    public boolean hasRecentRewardedBattle(long userId, long opponentId,
                                           @NotNull Instant since) {
        try (Connection connection = connectionFactory.getConnection()) {
            return historyDao.hasRecentRewardedBattle(connection, userId, opponentId, since);
        } catch (SQLException exception) {
            throw new RuntimeException("Error checking recent rewarded battle", exception);
        }
    }
}
