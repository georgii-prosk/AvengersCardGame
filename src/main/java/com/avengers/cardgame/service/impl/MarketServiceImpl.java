package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.dto.PurchaseResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InvalidPriceException;
import com.avengers.cardgame.exception.ListingUnavailableException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.OwnListingException;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.MarketRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.repository.UserRepository;
import com.avengers.cardgame.service.DeckService;
import com.avengers.cardgame.service.MarketService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Реализация {@link MarketService}.
 */
public class MarketServiceImpl implements MarketService {

    /** Имя продавца, если профиль не найден. */
    private static final String UNKNOWN_SELLER_NAME = "Avenger";

    /** Репозиторий пользователей. */
    private final UserRepository userRepository;

    /** Репозиторий рынка. */
    private final MarketRepository marketRepository;

    /** Репозиторий героев. */
    private final HeroRepository heroRepository;

    /** Репозиторий карточек пользователей. */
    private final UserCardRepository userCardRepository;

    /** Сервис колод. */
    private final DeckService deckService;

    /** Комиссия рынка в процентах. */
    private final int marketCommissionPercent;

    /** Экономические параметры редкостей. */
    private final Map<HeroRarity, RarityConfig> rarityConfigs;

    /**
     * @param userRepository          репозиторий пользователей
     * @param marketRepository        репозиторий рынка
     * @param heroRepository          репозиторий героев
     * @param userCardRepository      репозиторий карточек пользователей
     * @param deckService             сервис колод
     * @param marketCommissionPercent комиссия рынка в процентах
     * @param rarityConfigs           экономические параметры редкостей
     */
    public MarketServiceImpl(UserRepository userRepository, MarketRepository marketRepository,
                             HeroRepository heroRepository,
                             UserCardRepository userCardRepository,
                             DeckService deckService,
                             int marketCommissionPercent,
                             Map<HeroRarity, RarityConfig> rarityConfigs) {
        this.userRepository = userRepository;
        this.marketRepository = marketRepository;
        this.heroRepository = heroRepository;
        this.userCardRepository = userCardRepository;
        this.deckService = deckService;
        this.marketCommissionPercent = marketCommissionPercent;
        this.rarityConfigs = rarityConfigs;
    }

    @Override
    public @NotNull MarketListing createListing(long sellerId, long heroId, int price) throws AppException {
        Hero hero = heroRepository.findById(heroId)
                .orElseThrow(() -> new IllegalArgumentException("Hero not found: " + heroId));
        validatePrice(price, hero.rarity());

        int available = Math.max(0, availableCopies(sellerId, heroId));
        if (available < 1) {
            throw new NotEnoughCardsException(heroId, 1, available);
        }
        return marketRepository.createListing(sellerId, heroId, price);
    }

    /**
     * Считает свободные копии карточки с учётом занятых слотов колоды.
     *
     * @param userId идентификатор игрока
     * @param heroId идентификатор героя
     * @return количество копий, доступных для продажи
     */
    private int availableCopies(long userId, long heroId) {
        Deck deck = deckService.getDeck(userId);
        int occupied = 0;
        for (int slot = 1; slot <= Deck.SLOT_COUNT; slot++) {
            if (deck.heroIdAt(slot).filter(id -> id == heroId).isPresent()) {
                occupied++;
            }
        }
        return userCardRepository.countByUserIdAndHeroId(userId, heroId) - occupied;
    }

    @Override
    public @NotNull PurchaseResult buy(long buyerId, long listingId) throws AppException {
        MarketListing listing = marketRepository.findById(listingId)
                .orElseThrow(() -> new ListingUnavailableException(listingId));
        if (listing.sellerId() == buyerId) {
            throw new OwnListingException(listingId);
        }
        int commission = listing.price() * marketCommissionPercent / 100;
        int sellerAmount = listing.price() - commission;

        MarketListing deleted = marketRepository.buy(buyerId, listingId, sellerAmount);
        return new PurchaseResult(buyerId, deleted.sellerId(), deleted.heroId(), deleted.price());
    }

    @Override
    public @NotNull MarketListing cancelListing(long sellerId, long listingId) throws ListingUnavailableException {
        try {
            return marketRepository.cancelListing(sellerId, listingId);
        } catch (ListingUnavailableException exception) {
            throw exception;
        } catch (AppException exception) {
            throw new IllegalStateException("Unexpected error cancelling listing", exception);
        }
    }

    @Override
    public @NotNull Optional<MarketItemView> getListing(long listingId) {
        return marketRepository.findById(listingId)
                .flatMap(this::toMarketItemView);
    }

    @Override
    public @NotNull List<MarketItemView> getActiveListings() {
        return getActiveListings(null);
    }

    @Override
    public @NotNull List<MarketItemView> getActiveListings(@Nullable HeroRarity rarity) {
        return marketRepository.findAllActive().stream()
                .filter(listing -> rarity == null || heroRepository.findById(listing.heroId())
                        .map(hero -> hero.rarity() == rarity)
                        .orElse(false))
                .map(this::toMarketItemView)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public @NotNull List<MarketItemView> getUserListings(long sellerId) {
        return marketRepository.findBySeller(sellerId).stream()
                .map(this::toMarketItemView)
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * Проверяет допустимость цены для указанной редкости.
     *
     * @param price  цена лота
     * @param rarity редкость героя
     * @throws InvalidPriceException если цена вне допустимого диапазона
     */
    private void validatePrice(int price, HeroRarity rarity) throws InvalidPriceException {
        RarityConfig rarityConfig = rarityConfigs.get(rarity);
        if (rarityConfig == null) {
            throw new IllegalStateException("Missing rarity config for " + rarity);
        }
        if (price < rarityConfig.minPrice() || price > rarityConfig.maxPrice()) {
            throw new InvalidPriceException(price, rarityConfig.minPrice(), rarityConfig.maxPrice());
        }
    }

    /**
     * Преобразует лот в объявление рынка.
     *
     * @param listing лот
     * @return объявление рынка или пустой {@link Optional}, если герой отсутствует в справочнике
     */
    private @NotNull Optional<MarketItemView> toMarketItemView(MarketListing listing) {
        return heroRepository.findById(listing.heroId())
                .map(hero -> {
                    String sellerName = userRepository.findByUserId(listing.sellerId())
                            .map(User::playerName)
                            .map(PlayerName::value)
                            .orElse(UNKNOWN_SELLER_NAME);
                    return new MarketItemView(listing, hero, sellerName);
                });
    }
}
