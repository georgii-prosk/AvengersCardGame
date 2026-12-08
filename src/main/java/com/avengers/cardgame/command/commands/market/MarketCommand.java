package com.avengers.cardgame.command.commands.market;

import java.util.List;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.presentation.MarketRenderer;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.MarketService;
import com.avengers.cardgame.service.UserService;

/**
 * Команда /market: просмотр, фильтры, свои лоты, покупка и снятие.
 */
public final class MarketCommand extends StatefulCommand<
        MarketState, MarketEvent, MarketData> {

    private final MarketPresenter presenter;
    private final StateMachine<MarketState, MarketEvent, MarketData, CommandRuntime, Outgoing> machine;
    private final EventParser<MarketState, MarketEvent, MarketData> parser;

    public MarketCommand(
            MarketService marketService,
            HeroRepository heroRepository,
            UserService userService,
            String currencyEmoji,
            int commissionPercent,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/market"), "открыть рынок лотов.",
                tokenGenerator, callbackCodec, messages);
        this.presenter = new MarketPresenter(marketService, currencyEmoji, commissionPercent);
        this.machine = new MarketTransitions(
                marketService, heroRepository, userService, presenter, messages).build();
        this.parser = new MarketEventParser();
    }

    @Override
    protected StateMachine<MarketState, MarketEvent, MarketData, CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<MarketState, MarketEvent, MarketData> parser() {
        return parser;
    }

    @Override
    protected MarketState initialState() {
        return MarketState.BROWSING;
    }

    @Override
    protected MarketData initialData() {
        return new MarketData(1, MarketRenderer.ALL_FILTER, null);
    }

    @Override
    protected List<Outgoing> prompt(MarketState state, MarketData data, CommandRuntime runtime) {
        return switch (state) {
            case BROWSING -> presenter.market(data, runtime);
            case USER_LISTINGS -> presenter.userListings(runtime);
            case CONFIRM_BUY -> data.listingId() == null
                    ? presenter.market(data, runtime)
                    : presenter.listing(data.listingId())
                            .map(item -> presenter.buyConfirmation(item, runtime))
                            .orElseGet(() -> presenter.market(data, runtime));
        };
    }
}
