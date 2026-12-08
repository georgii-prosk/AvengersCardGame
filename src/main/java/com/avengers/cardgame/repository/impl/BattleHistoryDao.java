package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.BattleHistoryEntry;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Optional;

/**
 * DAO для работы с таблицей {@code battle_history}.
 */
final class BattleHistoryDao {

    private static final String SQL_INSERT = """
            INSERT INTO battle_history (
                attacker_id, defender_id, bot, opponent_name, battle_day,
                occurred_at, player_won, rewarded,
                attacker_gems, attacker_rating_delta,
                defender_gems, defender_rating_delta,
                attacker_deck, defender_deck
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb)
            """;

    private static final String SQL_FIND_LAST_BATTLE_AT = """
            SELECT MAX(occurred_at) AS last_battle_at
            FROM battle_history
            WHERE attacker_id = ?
            """;

    private static final String SQL_HAS_RECENT_REWARDED = """
            SELECT EXISTS (
                SELECT 1
                FROM battle_history
                WHERE rewarded = TRUE
                  AND occurred_at > ?
                  AND (
                      (attacker_id = ? AND defender_id = ?)
                      OR (attacker_id = ? AND defender_id = ?)
                  )
            )
            """;

    private final BattleDeckJsonCodec deckCodec = new BattleDeckJsonCodec();

    /**
     * Сохраняет запись истории боя.
     *
     * @param connection соединение с БД
     * @param entry      запись истории
     * @throws SQLException при ошибке запроса
     */
    void insert(Connection connection, BattleHistoryEntry entry) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, entry.attackerId());
            if (entry.defenderId() == null) {
                statement.setNull(2, Types.BIGINT);
            } else {
                statement.setLong(2, entry.defenderId());
            }
            statement.setBoolean(3, entry.bot());
            statement.setString(4, entry.opponentName());
            statement.setDate(5, Date.valueOf(entry.battleDay()));
            statement.setTimestamp(6, Timestamp.from(entry.occurredAt()));
            statement.setBoolean(7, entry.playerWon());
            statement.setBoolean(8, entry.rewarded());
            statement.setInt(9, entry.attackerRewards().gems());
            statement.setInt(10, entry.attackerRewards().ratingDelta());
            statement.setInt(11, entry.defenderRewards().gems());
            statement.setInt(12, entry.defenderRewards().ratingDelta());
            statement.setString(13, deckCodec.encode(entry.attackerDeck()));
            statement.setString(14, deckCodec.encode(entry.defenderDeck()));
            statement.executeUpdate();
        }
    }

    /**
     * Возвращает время последнего боя, начатого игроком.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @return время последнего боя, если бои были
     * @throws SQLException при ошибке запроса
     */
    Optional<Instant> findLastBattleAt(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_LAST_BATTLE_AT)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                Timestamp timestamp = resultSet.getTimestamp("last_battle_at");
                return timestamp == null
                        ? Optional.empty()
                        : Optional.of(timestamp.toInstant());
            }
        }
    }

    /**
     * Проверяет, была ли недавно награждена пара игроков.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @param opponentId идентификатор соперника
     * @param since      начало окна проверки
     * @return {@code true}, если награда за эту пару уже была
     * @throws SQLException при ошибке запроса
     */
    boolean hasRecentRewardedBattle(Connection connection, long userId,
                                    long opponentId, Instant since) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_HAS_RECENT_REWARDED)) {
            statement.setTimestamp(1, Timestamp.from(since));
            statement.setLong(2, userId);
            statement.setLong(3, opponentId);
            statement.setLong(4, opponentId);
            statement.setLong(5, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getBoolean(1);
            }
        }
    }
}
