package com.avengers.cardgame.fakes;

import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.dto.PurchaseResult;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.service.MarketService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Фейковый сервис рынка для тестов обработчиков команд.
 */
public class FakeMarketService implements MarketService {

    /** Лот, возвращаемый при создании. */
    private MarketListing listingToCreate;

    /**
     * Задаёт лот, возвращаемый при создании.
     *
     * @param listing лот
     */
    public void createReturns(@NotNull MarketListing listing) {
        this.listingToCreate = listing;
    }

    @Override
    public @NotNull MarketListing createListing(long sellerId, long heroId, int price) {
        if (listingToCreate == null) {
            throw new UnsupportedOperationException("FakeMarketService has no listing to create");
        }
        return listingToCreate;
    }

    @Override
    public @NotNull PurchaseResult buy(long buyerId, long listingId) {
        throw new UnsupportedOperationException("Buy is not used in market command tests");
    }

    @Override
    public @NotNull MarketListing cancelListing(long sellerId, long listingId) {
        throw new UnsupportedOperationException("Cancel is not used in market command tests");
    }

    @Override
    public @NotNull Optional<MarketItemView> getListing(long listingId) {
        return Optional.empty();
    }

    @Override
    public @NotNull List<MarketItemView> getActiveListings() {
        return List.of();
    }

    @Override
    public @NotNull List<MarketItemView> getActiveListings(@Nullable HeroRarity rarity) {
        return List.of();
    }

    @Override
    public @NotNull List<MarketItemView> getUserListings(long sellerId) {
        return List.of();
    }
}
