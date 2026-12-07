package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.PromoReward;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DAO для работы с таблицей {@code promo_activations}.
 */
final class PromoActivationDao {

    /** Запрос для проверки повторной активации. */
    private static final String SQL_EXISTS = """
            SELECT 1 FROM promo_activations
            WHERE promo_code_id = ? AND user_id = ?
            """;

    /** Запрос для сохранения активации. */
    private static final String SQL_INSERT = """
            INSERT INTO promo_activations
                (promo_code_id, user_id, granted_rewards, activated_at)
            VALUES (?, ?, ?::jsonb, ?)
            """;

    /** Кодек наград. */
    private final PromoRewardJsonCodec rewardCodec = new PromoRewardJsonCodec();

    /**
     * Проверяет, активировал ли пользователь промокод.
     *
     * @param connection  соединение с БД
     * @param promoCodeId идентификатор промокода
     * @param userId      идентификатор пользователя
     * @return {@code true}, если активация уже есть
     * @throws SQLException при ошибке запроса
     */
    boolean exists(Connection connection, long promoCodeId, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_EXISTS)) {
            statement.setLong(1, promoCodeId);
            statement.setLong(2, userId);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Сохраняет активацию промокода.
     *
     * @param connection     соединение с БД
     * @param promoCodeId    идентификатор промокода
     * @param userId         идентификатор пользователя
     * @param grantedRewards фактически выданные награды
     * @param activatedAt    момент активации
     * @throws SQLException при ошибке запроса
     */
    void insert(
            Connection connection,
            long promoCodeId,
            long userId,
            List<PromoReward> grantedRewards,
            LocalDateTime activatedAt
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, promoCodeId);
            statement.setLong(2, userId);
            statement.setString(3, rewardCodec.encode(grantedRewards));
            statement.setTimestamp(4, Timestamp.valueOf(activatedAt));
            statement.executeUpdate();
        }
    }
}
