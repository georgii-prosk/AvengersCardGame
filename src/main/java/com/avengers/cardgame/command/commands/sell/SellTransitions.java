package com.avengers.cardgame.command.commands.sell;

import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InvalidPriceException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.MarketService;

import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария продажи.
 */
public final class SellTransitions {

    private final MarketService marketService;
    private final HeroRepository heroRepository;
    private final SellPresenter presenter;
    private final CommandMessages messages;

    public SellTransitions(
            MarketService marketService,
            HeroRepository heroRepository,
            SellPresenter presenter,
            CommandMessages messages
    ) {
        this.marketService = marketService;
        this.heroRepository = heroRepository;
        this.presenter = presenter;
        this.messages = messages;
    }

    public StateMachine<SellState, SellEvent, SellData, CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<SellState, SellEvent, SellData, CommandRuntime, Outgoing>()
                .from(SellState.SELECT_CARD)
                    .on(SellEvent.Page.class, (state, data, event, runtime) -> {
                        SellData updated = data.withPage(event.page());
                        return new TransitionResult<>(
                                Optional.of(SellState.SELECT_CARD), updated,
                                presenter.selection(updated, runtime));
                    })
                    .on(SellEvent.Pick.class, (state, data, event, runtime) -> {
                        Optional<Hero> hero = presenter.hero(runtime.userId(), event.heroId());
                        if (hero.isEmpty()) {
                            return new TransitionResult<>(
                                    Optional.of(SellState.SELECT_CARD), data,
                                    List.of(presenter.missingCard(runtime).getFirst(),
                                            presenter.selection(data, runtime).getFirst()));
                        }

                        RarityConfig config = presenter.rarityConfig(hero.get().rarity());
                        SellData updated = data.withHero(
                                hero.get().id(), config.minPrice(), config.maxPrice());
                        return new TransitionResult<>(
                                Optional.of(SellState.AWAIT_PRICE), updated,
                                presenter.price(updated, hero.get(), runtime));
                    })
                    .on(SellEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(SellState.AWAIT_PRICE)
                    .on(SellEvent.Price.class, (state, data, event, runtime) -> {
                        Optional<Hero> hero = presenter.hero(runtime.userId(), data.heroId());
                        if (hero.isEmpty()) {
                            SellData updated = data.withPage(1);
                            return new TransitionResult<>(
                                    Optional.of(SellState.SELECT_CARD), updated,
                                    presenter.selection(updated, runtime));
                        }

                        if (event.price() < data.minPrice() || event.price() > data.maxPrice()) {
                            return new TransitionResult<>(
                                    Optional.of(SellState.AWAIT_PRICE), data,
                                    List.of(presenter.invalidPrice(
                                                    data.minPrice(), data.maxPrice(), runtime).getFirst(),
                                            presenter.price(data, hero.get(), runtime).getFirst()));
                        }

                        SellData updated = data.withPrice(event.price());
                        return new TransitionResult<>(
                                Optional.of(SellState.CONFIRM), updated,
                                presenter.confirmation(updated, hero.get(), runtime));
                    })
                    .on(SellEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(SellState.CONFIRM)
                    .on(SellEvent.Confirm.class, (state, data, event, runtime) -> {
                        try {
                            MarketListing listing = marketService.createListing(
                                    runtime.userId(), event.heroId(), event.price());
                            Hero hero = heroRepository.findById(listing.heroId()).orElse(null);
                            return new TransitionResult<>(
                                    Optional.empty(), data,
                                    presenter.created(listing, hero, runtime));
                        } catch (NotEnoughCardsException exception) {
                            return new TransitionResult<>(
                                    Optional.of(SellState.CONFIRM), data,
                                    presenter.missingCard(runtime));
                        } catch (InvalidPriceException exception) {
                            return new TransitionResult<>(
                                    Optional.of(SellState.CONFIRM), data,
                                    presenter.invalidPrice(
                                            exception.minPrice(), exception.maxPrice(), runtime));
                        } catch (AppException exception) {
                            return new TransitionResult<>(
                                    Optional.of(SellState.CONFIRM), data,
                                    List.of(new Outgoing(runtime.chatId(),
                                            new Message(messages.error()))));
                        }
                    })
                    .on(SellEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .build();
    }

    private TransitionResult<SellState, SellData, Outgoing> cancel(
            SellData data, CommandRuntime runtime
    ) {
        return new TransitionResult<>(
                Optional.empty(), data,
                List.of(new Outgoing(runtime.chatId(), new Message(messages.cancelled()))));
    }
}
