package com.avengers.cardgame.service;

import com.avengers.cardgame.exception.InvalidDeckSlotException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.UserCard;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Сервис колоды игрока.
 */
public interface DeckService {

    /**
     * Возвращает колоду игрока.
     *
     * @param userId идентификатор игрока
     * @return колода; пустые слоты представлены {@link java.util.Optional#empty()}
     */
    @NotNull Deck getDeck(long userId);

    /**
     * Ставит карточку в слот колоды.
     * <p>
     * Карточка должна быть в коллекции, не быть выставленной на рынок
     * и иметь свободную копию сверх уже занятых слотов. Проверка и
     * сохранение выполняются атомарно.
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

    /**
     * Возвращает карточки, доступные для добавления в колоду.
     * <p>
     * Учитываются копии, уже занятые слотами колоды и выставленные на рынок.
     *
     * @param userId идентификатор игрока
     * @return карточки с доступным количеством копий
     */
    @NotNull List<UserCard> getAvailableCards(long userId);
}
