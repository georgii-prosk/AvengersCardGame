package com.avengers.cardgame.repository;

import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.model.TopPlayer;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.List;

/**
 * Репозиторий боевого состояния, рейтинга и итогов боёв.
 */
public interface BattleRepository {

    /**
     * Возвращает боевое состояние игрока.
     * <p>
     * Если записи ещё нет, возвращается состояние по умолчанию
     * с указанным начальным рейтингом и нулевыми счётчиками. Если запись
     * относится к другому игровому дню, суточные счётчики возвращаются
     * нулевыми. Запись при этом не создаётся: её создаст применение
     * первого итога боя.
     *
     * @param userId        идентификатор игрока
     * @param initialRating рейтинг нового игрока
     * @param battleDay     текущие игровые сутки
     * @return боевое состояние
     */
    @NotNull PlayerBattleState getState(long userId, int initialRating, @NotNull LocalDate battleDay);

    /**
     * Возвращает игроков с полной колодой, кроме указанного.
     *
     * @param userId        идентификатор игрока, которого нужно исключить
     * @param initialRating рейтинг игроков без боевого состояния
     * @return соперники, отсортированные по рейтингу по убыванию
     */
    @NotNull List<BattleOpponent> findOpponents(long userId, int initialRating);

    /**
     * Возвращает верхнюю часть рейтинговой таблицы.
     *
     * @param limit         количество мест
     * @param initialRating рейтинг игроков без боевого состояния
     * @return игроки с уникальными местами от 1
     */
    @NotNull List<TopPlayer> findTop(int limit, int initialRating);

    /**
     * Возвращает место игрока в рейтинговой таблице.
     *
     * @param userId        идентификатор игрока
     * @param initialRating рейтинг игрока без боевого состояния
     * @return место игрока
     * @throws UserNotFoundException если пользователь не найден
     */
    @NotNull TopPlayer findPlayerPlace(long userId, int initialRating) throws UserNotFoundException;

    /**
     * Применяет итог PvP-боя к обоим игрокам одной транзакцией.
     * <p>
     * Обновляются балансы, рейтинг с ограничением снизу нулём,
     * победы и поражения, суточные счётчики. Блокировки строк
     * берутся в порядке возрастания идентификаторов.
     *
     * @param settlement итог боя
     * @throws UserNotFoundException если один из игроков не найден
     */
    void apply(@NotNull PvpSettlement settlement) throws UserNotFoundException;

    /**
     * Применяет итог боя с ботом одной транзакцией.
     * <p>
     * Обновляются баланс и суточный счётчик награждённых побед.
     * Рейтинг и статистика PvP не меняются.
     *
     * @param settlement итог боя
     * @throws UserNotFoundException если игрок не найден
     */
    void apply(@NotNull BotBattleSettlement settlement) throws UserNotFoundException;
}
