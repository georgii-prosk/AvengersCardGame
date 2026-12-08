package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.TopPlayer;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO для боевого состояния, рейтинга и рейтинговых запросов.
 */
final class PlayerBattleStateDao {

    /** Запрос для чтения состояния игрока. */
    private static final String SQL_FIND_STATE = """
            SELECT user_id, rating, wins, losses, battle_day, attacks_today, bot_wins_today
            FROM player_battle_state
            WHERE user_id = ?
            """;

    /** Запрос для чтения состояния игрока с блокировкой строки. */
    private static final String SQL_LOCK_STATE =
            "SELECT user_id FROM player_battle_state WHERE user_id = ? FOR UPDATE";

    /** Запрос для создания записи игрока без боёв. */
    private static final String SQL_INSERT_IF_ABSENT = """
            INSERT INTO player_battle_state
                (user_id, rating, wins, losses, battle_day, attacks_today, bot_wins_today)
            VALUES (?, ?, 0, 0, ?, 0, 0)
            ON CONFLICT (user_id) DO NOTHING
            """;

    /** Запрос для применения изменений состояния игрока. */
    private static final String SQL_APPLY_CHANGE = """
            UPDATE player_battle_state
            SET rating = GREATEST(0, rating + ?),
                wins = wins + ?,
                losses = losses + ?,
                attacks_today = (CASE WHEN battle_day = ? THEN attacks_today ELSE 0 END) + ?,
                bot_wins_today = (CASE WHEN battle_day = ? THEN bot_wins_today ELSE 0 END) + ?,
                battle_day = ?
            WHERE user_id = ?
            """;

    /** Запрос для поиска соперников с полной колодой. */
    private static final String SQL_FIND_OPPONENTS = """
            SELECT u.telegram_id, u.display_name, COALESCE(bs.rating, ?) AS rating
            FROM users u
            JOIN (
                SELECT user_id
                FROM deck_slots
                GROUP BY user_id
                HAVING COUNT(*) = 3
            ) d ON d.user_id = u.telegram_id
            LEFT JOIN player_battle_state bs ON bs.user_id = u.telegram_id
            WHERE u.telegram_id <> ?
            ORDER BY rating DESC, u.telegram_id
            """;

    /** Запрос для чтения верхней части рейтинга. */
    private static final String SQL_FIND_TOP = """
            SELECT u.telegram_id, u.display_name, COALESCE(bs.rating, ?) AS rating
            FROM users u
            LEFT JOIN player_battle_state bs ON bs.user_id = u.telegram_id
            ORDER BY rating DESC, u.telegram_id
            LIMIT ?
            """;

    /** Запрос для чтения игрока и его рейтинга. */
    private static final String SQL_FIND_RANKED_PLAYER = """
            SELECT u.telegram_id, u.display_name, COALESCE(bs.rating, ?) AS rating
            FROM users u
            LEFT JOIN player_battle_state bs ON bs.user_id = u.telegram_id
            WHERE u.telegram_id = ?
            """;

    /** Запрос для подсчёта игроков выше по рейтингу. */
    private static final String SQL_COUNT_BETTER_RATED = """
            SELECT COUNT(*)
            FROM users u
            LEFT JOIN player_battle_state bs ON bs.user_id = u.telegram_id
            WHERE COALESCE(bs.rating, ?) > ?
               OR (COALESCE(bs.rating, ?) = ? AND u.telegram_id < ?)
            """;

    /**
     * Возвращает сохранённое состояние игрока.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @return состояние, если запись существует
     * @throws SQLException при ошибке запроса
     */
    Optional<PlayerBattleState> findState(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_STATE)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapState(resultSet))
                        : Optional.empty();
            }
        }
    }

    /**
     * Блокирует строку состояния игрока до конца транзакции.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @throws SQLException при ошибке запроса
     */
    void lockState(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_LOCK_STATE)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
            }
        }
    }

    /**
     * Создаёт запись состояния, если её ещё нет.
     *
     * @param connection   соединение с БД
     * @param userId       идентификатор игрока
     * @param initialRating начальный рейтинг
     * @param battleDay    игровые сутки
     * @throws SQLException при ошибке запроса
     */
    void insertIfAbsent(Connection connection, long userId, int initialRating,
                        Date battleDay) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT_IF_ABSENT)) {
            statement.setLong(1, userId);
            statement.setInt(2, initialRating);
            statement.setDate(3, battleDay);
            statement.executeUpdate();
        }
    }

    /**
     * Применяет изменение состояния одного игрока.
     *
     * @param connection соединение с БД
     * @param change     изменение состояния
     * @param battleDay  игровые сутки боя
     * @throws SQLException при ошибке запроса
     */
    void applyChange(Connection connection, BattlePlayerChange change, Date battleDay)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_APPLY_CHANGE)) {
            statement.setInt(1, change.ratingDelta());
            statement.setInt(2, change.winsIncrement());
            statement.setInt(3, change.lossesIncrement());
            statement.setDate(4, battleDay);
            statement.setInt(5, change.attacksIncrement());
            statement.setDate(6, battleDay);
            statement.setInt(7, change.botWinsIncrement());
            statement.setDate(8, battleDay);
            statement.setLong(9, change.userId());
            statement.executeUpdate();
        }
    }

    /**
     * Возвращает игроков с полной колодой, кроме указанного.
     *
     * @param connection    соединение с БД
     * @param excludeUserId идентификатор исключаемого игрока
     * @param initialRating рейтинг игроков без боёв
     * @return соперники по убыванию рейтинга
     * @throws SQLException при ошибке запроса
     */
    List<BattleOpponent> findOpponents(Connection connection, long excludeUserId,
                                       int initialRating) throws SQLException {
        List<BattleOpponent> opponents = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_OPPONENTS)) {
            statement.setInt(1, initialRating);
            statement.setLong(2, excludeUserId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    opponents.add(new BattleOpponent(
                            resultSet.getLong("telegram_id"),
                            resultSet.getString("display_name"),
                            resultSet.getInt("rating")
                    ));
                }
            }
        }
        return opponents;
    }

    /**
     * Возвращает верхнюю часть рейтинговой таблицы.
     *
     * @param connection    соединение с БД
     * @param limit         количество мест
     * @param initialRating рейтинг игроков без боёв
     * @return игроки с местами от 1
     * @throws SQLException при ошибке запроса
     */
    List<TopPlayer> findTop(Connection connection, int limit, int initialRating)
            throws SQLException {
        List<TopPlayer> top = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_TOP)) {
            statement.setInt(1, initialRating);
            statement.setInt(2, limit);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    top.add(new TopPlayer(
                            top.size() + 1,
                            resultSet.getLong("telegram_id"),
                            resultSet.getString("display_name"),
                            resultSet.getInt("rating")
                    ));
                }
            }
        }
        return top;
    }

    /**
     * Возвращает место игрока в рейтинге.
     *
     * @param connection    соединение с БД
     * @param userId        идентификатор игрока
     * @param initialRating рейтинг игрока без боёв
     * @return место игрока, если пользователь найден
     * @throws SQLException при ошибке запроса
     */
    Optional<TopPlayer> findPlayerPlace(Connection connection, long userId, int initialRating)
            throws SQLException {
        long playerId;
        String name;
        int rating;
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_RANKED_PLAYER)) {
            statement.setInt(1, initialRating);
            statement.setLong(2, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                playerId = resultSet.getLong("telegram_id");
                name = resultSet.getString("display_name");
                rating = resultSet.getInt("rating");
            }
        }
        int betterRated = countBetterRated(connection, playerId, rating, initialRating);
        return Optional.of(new TopPlayer(betterRated + 1, playerId, name, rating));
    }

    /**
     * Считает игроков, стоящих выше по рейтингу с учётом tie-break по идентификатору.
     *
     * @param connection    соединение с БД
     * @param userId        идентификатор игрока
     * @param rating        рейтинг игрока
     * @param initialRating рейтинг игроков без боёв
     * @return количество игроков выше
     * @throws SQLException при ошибке запроса
     */
    private int countBetterRated(Connection connection, long userId, int rating,
                                 int initialRating) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT_BETTER_RATED)) {
            statement.setInt(1, initialRating);
            statement.setInt(2, rating);
            statement.setInt(3, initialRating);
            statement.setInt(4, rating);
            statement.setLong(5, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    /**
     * Преобразует текущую строку {@link ResultSet} в боевое состояние.
     *
     * @param resultSet результат SQL-запроса
     * @return боевое состояние игрока
     * @throws SQLException при ошибке чтения полей
     */
    private PlayerBattleState mapState(ResultSet resultSet) throws SQLException {
        return new PlayerBattleState(
                resultSet.getLong("user_id"),
                resultSet.getInt("rating"),
                resultSet.getInt("wins"),
                resultSet.getInt("losses"),
                resultSet.getDate("battle_day").toLocalDate(),
                resultSet.getInt("attacks_today"),
                resultSet.getInt("bot_wins_today")
        );
    }
}
