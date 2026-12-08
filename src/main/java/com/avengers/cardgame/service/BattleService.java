package com.avengers.cardgame.service;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.exception.BattleCooldownException;
import com.avengers.cardgame.exception.BattleInProgressException;
import com.avengers.cardgame.exception.DeckIncompleteException;
import com.avengers.cardgame.exception.OpponentUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.TopPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Сервис боёв, рейтинга и топа игроков.
 */
public interface BattleService {

    /**
     * Возвращает боевое состояние игрока.
     * <p>
     * Если игрок ещё не сражался, возвращается состояние с начальным
     * рейтингом и нулевыми счётчиками.
     *
     * @param userId идентификатор игрока
     * @return боевое состояние
     */
    @NotNull PlayerBattleState getState(long userId);

    /**
     * Возвращает игроков с полной колодой, доступных как соперники.
     * <p>
     * Сам игрок в список не входит. Список отсортирован по рейтингу
     * по убыванию.
     *
     * @param userId идентификатор игрока
     * @return доступные соперники
     */
    @NotNull List<BattleOpponent> findOpponents(long userId);

    /**
     * Возвращает верхнюю часть рейтинговой таблицы.
     *
     * @param limit количество мест
     * @return игроки с уникальными местами от 1
     * @throws IllegalArgumentException если {@code limit} не положительный
     */
    @NotNull List<TopPlayer> getTop(int limit);

    /**
     * Возвращает место игрока в рейтинговой таблице.
     *
     * @param userId идентификатор игрока
     * @return место игрока; для игрока без боёв используется начальный рейтинг
     * @throws UserNotFoundException если игрок не найден
     */
    @NotNull TopPlayer getPlayerPlace(long userId) throws UserNotFoundException;

    /**
     * Возвращает актуальные условия боя с ботом.
     * <p>
     * Используется для экрана подтверждения: награда и остаток
     * суточного лимита перечитываются перед боем.
     *
     * @param userId идентификатор игрока
     * @param level  настройки уровня бота
     * @return условия боя
     * @throws DeckIncompleteException если колода игрока неполная
     */
    @NotNull BotBattlePreview previewBot(long userId, @NotNull BotLevelConfig level) throws DeckIncompleteException;

    /**
     * Проводит бой с ботом.
     * <p>
     * Бой не меняет рейтинг и статистику PvP. Повторное нажатие
     * во время обработки не создаёт второй бой.
     *
     * @param userId идентификатор игрока
     * @param level  настройки уровня бота
     * @return отчёт о бое
     * @throws DeckIncompleteException   если колода игрока неполная
     * @throws BattleInProgressException если бой этого игрока уже обрабатывается
     * @throws BattleCooldownException   если кулдаун между боями ещё не истёк
     * @throws UserNotFoundException     если игрок не найден при применении итога
     */
    @NotNull BattleReport battleBot(long userId, @NotNull BotLevelConfig level)
            throws DeckIncompleteException, BattleInProgressException,
            BattleCooldownException, UserNotFoundException;

    /**
     * Проводит бой со случайным соперником.
     * <p>
     * Соперник выбирается равновероятно среди игроков с полной колодой,
     * кроме самого игрока.
     *
     * @param userId идентификатор игрока
     * @return отчёт о бое
     * @throws DeckIncompleteException       если колода игрока неполная
     * @throws OpponentUnavailableException  если подходящих соперников нет
     * @throws BattleInProgressException     если бой этого игрока уже обрабатывается
     * @throws BattleCooldownException       если кулдаун между боями ещё не истёк
     * @throws UserNotFoundException         если участник не найден при применении итога
     */
    @NotNull BattleReport battleRandom(long userId)
            throws DeckIncompleteException, OpponentUnavailableException,
            BattleInProgressException, BattleCooldownException, UserNotFoundException;

    /**
     * Проводит бой с выбранным соперником.
     * <p>
     * Колода соперника перечитывается перед боем. Защищающийся получает
     * уведомление; ошибка отправки не отменяет результат боя.
     *
     * @param userId     идентификатор атакующего
     * @param opponentId идентификатор защищающегося
     * @return отчёт о бое
     * @throws DeckIncompleteException      если колода игрока неполная
     * @throws OpponentUnavailableException если соперник недоступен
     * @throws BattleInProgressException    если бой этого игрока уже обрабатывается
     * @throws BattleCooldownException      если кулдаун между боями ещё не истёк
     * @throws UserNotFoundException        если участник не найден при применении итога
     */
    @NotNull BattleReport battle(long userId, long opponentId)
            throws DeckIncompleteException, OpponentUnavailableException,
            BattleInProgressException, BattleCooldownException, UserNotFoundException;
}
