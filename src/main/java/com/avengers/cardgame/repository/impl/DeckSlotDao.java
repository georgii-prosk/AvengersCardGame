package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.Deck;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO для работы с таблицей {@code deck_slots}.
 */
final class DeckSlotDao {

    /** Запрос для чтения слотов колоды. */
    private static final String SQL_FIND_BY_USER = """
            SELECT slot, hero_id
            FROM deck_slots
            WHERE user_id = ?
            ORDER BY slot
            """;

    /** Запрос для сохранения или замены слота. */
    private static final String SQL_SET_SLOT = """
            INSERT INTO deck_slots (user_id, slot, hero_id)
            VALUES (?, ?, ?)
            ON CONFLICT (user_id, slot)
            DO UPDATE SET hero_id = EXCLUDED.hero_id
            """;

    /** Запрос для очистки слота. */
    private static final String SQL_DELETE_SLOT =
            "DELETE FROM deck_slots WHERE user_id = ? AND slot = ?";

    /** Запрос для подсчёта занятых слотов героя, кроме указанного. */
    private static final String SQL_COUNT_OTHER_SLOTS = """
            SELECT COUNT(*)
            FROM deck_slots
            WHERE user_id = ? AND hero_id = ? AND slot <> ?
            """;

    /** Запрос для подсчёта всех слотов героя в колоде. */
    private static final String SQL_COUNT_SLOTS = """
            SELECT COUNT(*)
            FROM deck_slots
            WHERE user_id = ? AND hero_id = ?
            """;

    /**
     * Возвращает колоду игрока.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @return колода
     * @throws SQLException при ошибке запроса
     */
    Deck findByUserId(Connection connection, long userId) throws SQLException {
        List<Optional<Long>> slots = new ArrayList<>(List.of(
                Optional.empty(), Optional.empty(), Optional.empty()));
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int slot = resultSet.getInt("slot");
                    if (slot >= 1 && slot <= Deck.SLOT_COUNT) {
                        slots.set(slot - 1, Optional.of(resultSet.getLong("hero_id")));
                    }
                }
            }
        }
        return new Deck(userId, slots);
    }

    /**
     * Сохраняет или заменяет героя в слоте.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @param slot       номер слота
     * @param heroId     идентификатор героя
     * @throws SQLException при ошибке запроса
     */
    void setSlot(Connection connection, long userId, int slot, long heroId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_SET_SLOT)) {
            statement.setLong(1, userId);
            statement.setInt(2, slot);
            statement.setLong(3, heroId);
            statement.executeUpdate();
        }
    }

    /**
     * Очищает слот.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @param slot       номер слота
     * @throws SQLException при ошибке запроса
     */
    void deleteSlot(Connection connection, long userId, int slot) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_SLOT)) {
            statement.setLong(1, userId);
            statement.setInt(2, slot);
            statement.executeUpdate();
        }
    }

    /**
     * Считает слоты героя, кроме указанного.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @param heroId     идентификатор героя
     * @param slot       исключаемый слот
     * @return количество занятых слотов
     * @throws SQLException при ошибке запроса
     */
    int countOtherSlots(Connection connection, long userId, long heroId, int slot)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT_OTHER_SLOTS)) {
            statement.setLong(1, userId);
            statement.setLong(2, heroId);
            statement.setInt(3, slot);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    /**
     * Считает все слоты колоды, занятые героем.
     *
     * @param connection соединение с БД
     * @param userId     идентификатор игрока
     * @param heroId     идентификатор героя
     * @return количество занятых слотов
     * @throws SQLException при ошибке запроса
     */
    int countSlots(Connection connection, long userId, long heroId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT_SLOTS)) {
            statement.setLong(1, userId);
            statement.setLong(2, heroId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }
}
