package com.avengers.cardgame.command.commands.market;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.dto.PurchaseResult;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.presentation.MarketRenderer;
import com.avengers.cardgame.service.MarketService;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Формирует сообщения сценария рынка.
 */
public final class MarketPresenter {

    private final MarketService marketService;
    private final MarketRenderer renderer = new MarketRenderer();
    private final String currencyEmoji;
    private final int commissionPercent;

    public MarketPresenter(
            MarketService marketService,
            String currencyEmoji,
            int commissionPercent
    ) {
        this.marketService = marketService;
        this.currencyEmoji = currencyEmoji;
        this.commissionPercent = commissionPercent;
    }

    public List<Outgoing> market(MarketData data, CommandRuntime runtime) {
        List<MarketItemView> items = marketService.getActiveListings(rarity(data.filter()));
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderMarket(items, data.page(), currencyEmoji, data.filter(),
                        runtime.callbacks())));
    }

    public List<Outgoing> userListings(CommandRuntime runtime) {
        List<MarketItemView> items = marketService.getUserListings(runtime.userId());
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderUserListings(items, currencyEmoji, runtime.callbacks())));
    }

    public List<Outgoing> buyConfirmation(MarketItemView item, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderBuyConfirmation(item, currencyEmoji, runtime.callbacks())));
    }

    public List<Outgoing> purchaseSuccess(
            PurchaseResult result, Hero hero, User buyer, CommandRuntime runtime
    ) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderPurchaseSuccess(
                        result, hero, buyer.balance(), currencyEmoji)));
    }

    public List<Outgoing> sellerNotification(
            long listingId, PurchaseResult result, Hero hero, User buyer
    ) {
        int sellerAmount = result.price() - result.price() * commissionPercent / 100;
        return List.of(new Outgoing(result.sellerId(),
                renderer.renderSellerNotification(
                        listingId, result, hero, sellerAmount,
                        buyer.playerName().value(), currencyEmoji)));
    }

    public List<Outgoing> listingCancelled(
            MarketListing listing, Hero hero, CommandRuntime runtime
    ) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderListingCancelled(listing, hero)));
    }

    public List<Outgoing> ownListing(CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(), renderer.renderOwnListing()));
    }

    public List<Outgoing> listingUnavailable(CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(), renderer.renderListingUnavailable()));
    }

    public List<Outgoing> insufficientFunds(
            int required, int available, CommandRuntime runtime
    ) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderInsufficientFunds(required, available, currencyEmoji)));
    }

    public Optional<MarketItemView> listing(long listingId) {
        return marketService.getListing(listingId);
    }

    @Nullable
    public HeroRarity rarity(String filter) {
        if (filter == null || filter.isBlank() || MarketRenderer.ALL_FILTER.equals(filter)) {
            return null;
        }
        try {
            return HeroRarity.valueOf(filter.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
