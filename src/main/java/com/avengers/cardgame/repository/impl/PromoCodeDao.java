package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.PromoCode;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO для работы с таблицей {@code promo_codes}.
 */
final class PromoCodeDao {

    /** Запрос для поиска промокода по коду. */
    private static final String SQL_FIND_BY_CODE = """
            SELECT p.id, p.code, p.activation_limit, p.expires_on, p.active, p.rewards,
                   (SELECT COUNT(*) FROM promo_activations a
                    WHERE a.promo_code_id = p.id) AS activation_count
            FROM promo_codes p
            WHERE p.code = ?
            """;

    /** Запрос для поиска всех промокодов. */
    private static final String SQL_FIND_ALL = """
            SELECT p.id, p.code, p.activation_limit, p.expires_on, p.active, p.rewards,
                   (SELECT COUNT(*) FROM promo_activations a
                    WHERE a.promo_code_id = p.id) AS activation_count
            FROM promo_codes p
            ORDER BY p.id
            """;

    /** Запрос для поиска и блокировки промокода по идентификатору. */
    private static final String SQL_FIND_BY_ID_FOR_UPDATE = """
            SELECT p.id, p.code, p.activation_limit, p.expires_on, p.active, p.rewards,
                   (SELECT COUNT(*) FROM promo_activations a
                    WHERE a.promo_code_id = p.id) AS activation_count
            FROM promo_codes p
            WHERE p.id = ?
            FOR UPDATE
            """;

    /** Запрос для сохранения промокода с возвратом данных. */
    private static final String SQL_INSERT = """
            INSERT INTO promo_codes (code, activation_limit, expires_on, active, rewards)
            VALUES (?, ?, ?, ?, ?::jsonb)
            RETURNING id, code, activation_limit, expires_on, active, rewards,
                      0 AS activation_count
            """;

    /** Запрос для изменения признака активности. */
    private static final String SQL_SET_ACTIVE =
            "UPDATE promo_codes SET active = ? WHERE id = ?";

    /** Кодек наград. */
    private final PromoRewardJsonCodec rewardCodec = new PromoRewardJsonCodec();

    /**
     * Находит промокод по коду.
     *
     * @param connection соединение с БД
     * @param code       код промокода
     * @return промокод, если найден
     * @throws SQLException при ошибке запроса
     */
    Optional<PromoCode> findByCode(Connection connection, String code) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_CODE)) {
            statement.setString(1, code);
            return readPromoCode(statement);
        }
    }

    /**
     * Возвращает все промокоды.
     *
     * @param connection соединение с БД
     * @return список промокодов
     * @throws SQLException при ошибке запроса
     */
    List<PromoCode> findAll(Connection connection) throws SQLException {
        List<PromoCode> promoCodes = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                promoCodes.add(mapPromoCode(resultSet));
            }
        }
        return promoCodes;
    }

    /**
     * Находит и блокирует промокод по идентификатору.
     *
     * @param connection  соединение с БД
     * @param promoCodeId идентификатор промокода
     * @return промокод, если найден
     * @throws SQLException при ошибке запроса
     */
    Optional<PromoCode> findByIdForUpdate(Connection connection, long promoCodeId)
            throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement(SQL_FIND_BY_ID_FOR_UPDATE)) {
            statement.setLong(1, promoCodeId);
            return readPromoCode(statement);
        }
    }

    /**
     * Сохраняет новый промокод.
     *
     * @param connection соединение с БД
     * @param promoCode  промокод
     * @return сохранённый промокод с присвоенным идентификатором
     * @throws SQLException при ошибке запроса
     */
    PromoCode insert(Connection connection, PromoCode promoCode) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setString(1, promoCode.code());
            statement.setInt(2, promoCode.activationLimit());
            setExpiresOn(statement, promoCode.expiresOn());
            statement.setBoolean(4, promoCode.active());
            statement.setString(5, rewardCodec.encode(promoCode.rewards()));
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapPromoCode(resultSet);
                }
            }
        }
        throw new IllegalStateException("Failed to save promo code");
    }

    /**
     * Включает или отключает промокод.
     *
     * @param connection  соединение с БД
     * @param promoCodeId идентификатор промокода
     * @param active      новое состояние
     * @return {@code true}, если промокод найден
     * @throws SQLException при ошибке запроса
     */
    boolean setActive(Connection connection, long promoCodeId, boolean active)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_SET_ACTIVE)) {
            statement.setBoolean(1, active);
            statement.setLong(2, promoCodeId);
            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Устанавливает дату окончания в третий параметр запроса.
     *
     * @param statement запрос
     * @param expiresOn дата окончания
     * @throws SQLException при ошибке установки параметра
     */
    private void setExpiresOn(PreparedStatement statement, LocalDate expiresOn)
            throws SQLException {
        if (expiresOn == null) {
            statement.setNull(3, Types.DATE);
        } else {
            statement.setDate(3, Date.valueOf(expiresOn));
        }
    }

    /**
     * Читает промокод из результата запроса.
     *
     * @param statement выполненный запрос
     * @return промокод, если запрос вернул строку
     * @throws SQLException при ошибке чтения
     */
    private Optional<PromoCode> readPromoCode(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? Optional.of(mapPromoCode(resultSet)) : Optional.empty();
        }
    }

    /**
     * Преобразует текущую строку результата в промокод.
     *
     * @param resultSet результат SQL-запроса
     * @return промокод
     * @throws SQLException при ошибке чтения
     */
    private PromoCode mapPromoCode(ResultSet resultSet) throws SQLException {
        Date expiresOn = resultSet.getDate("expires_on");
        return new PromoCode(
                resultSet.getLong("id"),
                resultSet.getString("code"),
                resultSet.getInt("activation_limit"),
                expiresOn == null ? null : expiresOn.toLocalDate(),
                resultSet.getBoolean("active"),
                rewardCodec.decode(resultSet.getString("rewards")),
                resultSet.getInt("activation_count")
        );
    }
}
