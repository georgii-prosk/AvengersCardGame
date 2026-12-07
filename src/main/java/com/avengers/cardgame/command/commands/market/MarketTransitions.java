package com.avengers.cardgame.command.commands.market;

import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.dto.MarketItemView;
import com.avengers.cardgame.dto.PurchaseResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InsufficientFundsException;
import com.avengers.cardgame.exception.ListingUnavailableException;
import com.avengers.cardgame.exception.OwnListingException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.MarketService;
import com.avengers.cardgame.service.UserService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария рынка.
 */
public final class MarketTransitions {

    private final MarketService marketService;
    private final HeroRepository heroRepository;
    private final UserService userService;
    private final MarketPresenter presenter;
    private final CommandMessages messages;

    public MarketTransitions(
            MarketService marketService,
            HeroRepository heroRepository,
            UserService userService,
            MarketPresenter presenter,
            CommandMessages messages
    ) {
        this.marketService = marketService;
        this.heroRepository = heroRepository;
        this.userService = userService;
        this.presenter = presenter;
        this.messages = messages;
    }

    public StateMachine<MarketState, MarketEvent, MarketData, CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<MarketState, MarketEvent, MarketData,
                CommandRuntime, Outgoing>()
                .from(MarketState.BROWSING)
                    .on(MarketEvent.Page.class, (state, data, event, runtime) -> {
                        MarketData updated = new MarketData(event.page(), event.filter(), null);
                        return new TransitionResult<>(
                                Optional.of(MarketState.BROWSING), updated,
                                presenter.market(updated, runtime));
                    })
                    .on(MarketEvent.Filter.class, (state, data, event, runtime) -> {
                        MarketData updated = data.withFilter(event.filter());
                        return new TransitionResult<>(
                                Optional.of(MarketState.BROWSING), updated,
                                presenter.market(updated, runtime));
                    })
                    .on(MarketEvent.Mine.class, (state, data, event, runtime) ->
                            new TransitionResult<>(
                                    Optional.of(MarketState.USER_LISTINGS),
                                    data.withListing(null),
                                    presenter.userListings(runtime)))
                    .on(MarketEvent.Back.class, (state, data, event, runtime) ->
                            new TransitionResult<>(
                                    Optional.of(MarketState.BROWSING),
                                    data.withListing(null),
                                    presenter.market(data, runtime)))
                    .on(MarketEvent.Buy.class, (state, data, event, runtime) ->
                            openBuyConfirmation(data, event.listingId(), runtime))
                    .on(MarketEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(MarketState.USER_LISTINGS)
                    .on(MarketEvent.Back.class, (state, data, event, runtime) ->
                            new TransitionResult<>(
                                    Optional.of(MarketState.BROWSING),
                                    data.withListing(null),
                                    presenter.market(data, runtime)))
                    .on(MarketEvent.CancelListing.class, (state, data, event, runtime) ->
                            cancelListing(data, event.listingId(), runtime))
                    .on(MarketEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(MarketState.CONFIRM_BUY)
                    .on(MarketEvent.Confirm.class, (state, data, event, runtime) ->
                            confirmPurchase(data, event.listingId(), runtime))
                    .on(MarketEvent.Back.class, (state, data, event, runtime) ->
                            new TransitionResult<>(
                                    Optional.of(MarketState.BROWSING),
                                    data.withListing(null),
                                    presenter.market(data, runtime)))
                    .on(MarketEvent.Cancel.class, (state, data, event, runtime) ->
                            new TransitionResult<>(
                                    Optional.of(MarketState.BROWSING),
                                    data.withListing(null),
                                    presenter.market(data, runtime)))
                .build();
    }

    private TransitionResult<MarketState, MarketData, Outgoing> openBuyConfirmation(
            MarketData data, long listingId, CommandRuntime runtime
    ) {
        Optional<MarketItemView> listing = presenter.listing(listingId);
        if (listing.isEmpty()) {
            List<Outgoing> effects = new ArrayList<>();
            effects.addAll(presenter.listingUnavailable(runtime));
            effects.addAll(presenter.market(data, runtime));
            return new TransitionResult<>(
                    Optional.of(MarketState.BROWSING), data, effects);
        }

        if (listing.get().listing().sellerId() == runtime.userId()) {
            List<Outgoing> effects = new ArrayList<>();
            effects.addAll(presenter.ownListing(runtime));
            effects.addAll(presenter.market(data, runtime));
            return new TransitionResult<>(
                    Optional.of(MarketState.BROWSING), data, effects);
        }

        MarketData updated = data.withListing(listingId);
        return new TransitionResult<>(
                Optional.of(MarketState.CONFIRM_BUY), updated,
                presenter.buyConfirmation(listing.get(), runtime));
    }

    private TransitionResult<MarketState, MarketData, Outgoing> confirmPurchase(
            MarketData data, long listingId, CommandRuntime runtime
    ) {
        try {
            PurchaseResult result = marketService.buy(runtime.userId(), listingId);
            Hero hero = heroRepository.findById(result.heroId()).orElse(null);
            User buyer = userService.getByUserId(result.buyerId());

            List<Outgoing> effects =
                    new ArrayList<>(presenter.purchaseSuccess(result, hero, buyer, runtime));
            effects.addAll(presenter.sellerNotification(
                    listingId, result, hero, buyer));

            MarketData browsing = data.withListing(null);
            effects.addAll(presenter.market(browsing, runtime));
            return new TransitionResult<>(
                    Optional.of(MarketState.BROWSING), browsing, effects);
        } catch (InsufficientFundsException exception) {
            return new TransitionResult<>(
                    Optional.of(MarketState.CONFIRM_BUY), data,
                    presenter.insufficientFunds(
                            exception.required(), exception.available(), runtime));
        } catch (ListingUnavailableException | OwnListingException exception) {
            List<Outgoing> effects = new ArrayList<>();
            effects.addAll(presenter.listingUnavailable(runtime));
            MarketData browsing = data.withListing(null);
            effects.addAll(presenter.market(browsing, runtime));
            return new TransitionResult<>(
                    Optional.of(MarketState.BROWSING), browsing, effects);
        } catch (AppException exception) {
            return new TransitionResult<>(
                    Optional.of(MarketState.CONFIRM_BUY), data,
                    List.of(new Outgoing(runtime.chatId(),
                            new Message(messages.error()))));
        }
    }

    private TransitionResult<MarketState, MarketData, Outgoing> cancelListing(
            MarketData data, long listingId, CommandRuntime runtime
    ) {
        try {
            MarketListing listing = marketService.cancelListing(runtime.userId(), listingId);
            Hero hero = heroRepository.findById(listing.heroId()).orElse(null);
            List<Outgoing> effects = new ArrayList<>();
            effects.addAll(presenter.listingCancelled(listing, hero, runtime));
            effects.addAll(presenter.userListings(runtime));
            return new TransitionResult<>(
                    Optional.of(MarketState.USER_LISTINGS), data, effects);
        } catch (ListingUnavailableException exception) {
            List<Outgoing> effects = new ArrayList<>();
            effects.addAll(presenter.listingUnavailable(runtime));
            effects.addAll(presenter.userListings(runtime));
            return new TransitionResult<>(
                    Optional.of(MarketState.USER_LISTINGS), data, effects);
        }
    }

    private TransitionResult<MarketState, MarketData, Outgoing> cancel(
            MarketData data, CommandRuntime runtime
    ) {
        return new TransitionResult<>(
                Optional.empty(), data,
                List.of(new Outgoing(runtime.chatId(), new Message(messages.cancelled()))));
    }
}
