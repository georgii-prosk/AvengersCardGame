package com.avengers.cardgame.repository;

import com.avengers.cardgame.exception.InvalidDeckSlotException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Deck;
import org.jetbrains.annotations.NotNull;

/**
 * Репозиторий колод игроков.
 */
public interface DeckRepository {

    /**
     * Возвращает колоду игрока.
     * <p>
     * Если у игрока ещё нет сохранённых слотов, возвращается пустая колода.
     *
     * @param userId идентификатор игрока
     * @return колода игрока
     */
    @NotNull Deck findByUserId(long userId);

    /**
     * Ставит героя в слот колоды.
     * <p>
     * Проверка свободной копии, резервирование и сохранение выполняются
     * в одной транзакции. Карточка, выставленная на рынок или уже занятая
     * другими слотами сверх числа копий, не может быть добавлена.
     *
     * @param userId идентификатор игрока
     * @param slot   номер слота от 1 до 3
     * @param heroId идентификатор героя
     * @return обновлённая колода
     * @throws InvalidDeckSlotException если номер слота вне диапазона 1–3
     * @throws NotEnoughCardsException  если в коллекции нет свободной копии героя
     * @throws UserNotFoundException    если игрок не найден
     */
    @NotNull Deck setSlot(long userId, int slot, long heroId)
            throws InvalidDeckSlotException, NotEnoughCardsException, UserNotFoundException;

    /**
     * Очищает слот колоды.
     *
     * @param userId идентификатор игрока
     * @param slot   номер слота от 1 до 3
     * @return обновлённая колода
     * @throws InvalidDeckSlotException если номер слота вне диапазона 1–3
     * @throws UserNotFoundException    если игрок не найден
     */
    @NotNull Deck clearSlot(long userId, int slot) throws InvalidDeckSlotException, UserNotFoundException;
}
