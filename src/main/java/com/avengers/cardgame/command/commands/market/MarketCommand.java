package com.avengers.cardgame.command.commands.market;

import java.util.List;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.presentation.MarketRenderer;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.MarketService;
import com.avengers.cardgame.service.UserService;

import java.time.Clock;

/**
 * Команда /market: просмотр, фильтры, свои лоты, покупка и снятие.
 */
public final class MarketCommand extends StatefulCommand<
        MarketState, MarketEvent, MarketData> {

    private final MarketPresenter presenter;

    public MarketCommand(
            MarketService marketService,
            HeroRepository heroRepository,
            UserService userService,
            String currencyEmoji,
            int commissionPercent,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            Clock clock,
            CommandMessages messages
    ) {
        super(new CommandName("/market"), "открыть рынок лотов.",
                tokenGenerator, callbackCodec, clock, messages);
        this.presenter = new MarketPresenter(marketService, currencyEmoji, commissionPercent);
        initialize(
                new MarketTransitions(
                        marketService, heroRepository, userService, presenter, messages).build(),
                new MarketEventParser());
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
