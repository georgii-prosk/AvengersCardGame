package com.avengers.cardgame.service;

import com.avengers.cardgame.dto.PurchaseResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.ListingUnavailableException;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.model.MarketListing;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Сервис рынка: выставление, покупка и снятие лотов.
 */
public interface MarketService {

    /**
     * Выставляет карточку игрока на продажу.
     * <p>
     * Карточка резервируется и удаляется из коллекции продавца.
     *
     * @param sellerId идентификатор продавца
     * @param heroId   идентификатор героя
     * @param price    цена лота
     * @return созданный лот
     * @throws AppException если карточки нет или цена недопустима
     */
    @NotNull MarketListing createListing(long sellerId, long heroId, int price) throws AppException;

    /**
     * Покупает лот.
     * <p>
     * Покупатель платит цену лота, продавец получает сумму за вычетом комиссии,
     * карточка переходит покупателю. Все действия выполняются атомарно.
     *
     * @param buyerId   идентификатор покупателя
     * @param listingId идентификатор лота
     * @return результат покупки
     * @throws AppException если лот недоступен или не хватает средств
     */
    @NotNull PurchaseResult buy(long buyerId, long listingId) throws AppException;

    /**
     * Снимает лот с продажи и возвращает карточку в коллекцию.
     *
     * @param sellerId  идентификатор продавца
     * @param listingId идентификатор лота
     * @return снятый лот
     * @throws ListingUnavailableException если лот недоступен или принадлежит другому игроку
     */
    @NotNull MarketListing cancelListing(long sellerId, long listingId) throws ListingUnavailableException;

    /**
     * Возвращает готовое для отображения объявление по идентификатору лота.
     *
     * @param listingId идентификатор лота
     * @return объявление рынка или пустой {@link Optional}, если лот или герой не найден
     */
    @NotNull Optional<MarketItemView> getListing(long listingId);

    /**
     * Возвращает все активные лоты.
     *
     * @return список объявлений
     */
    @NotNull List<MarketItemView> getActiveListings();

    /**
     * Возвращает активные лоты указанной редкости.
     *
     * @param rarity редкость или {@code null} для всех редкостей
     * @return список объявлений
     */
    @NotNull List<MarketItemView> getActiveListings(@Nullable HeroRarity rarity);

    /**
     * Возвращает лоты игрока.
     *
     * @param sellerId идентификатор продавца
     * @return список объявлений
     */
    @NotNull List<MarketItemView> getUserListings(long sellerId);
}
