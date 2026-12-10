package com.avengers.cardgame.command.commands.sell;

import java.util.List;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.MarketService;

import java.util.Map;
import java.util.Optional;

/**
 * Команда /sell: выбор карточки, цены и подтверждение.
 */
public final class SellCommand extends StatefulCommand<SellState, SellEvent, SellData> {

    private final SellPresenter presenter;
    private final StateMachine<SellState, SellEvent, SellData, CommandRuntime, Outgoing> machine;
    private final EventParser<SellState, SellEvent, SellData> parser;

    public SellCommand(
            MarketService marketService,
            HeroRepository heroRepository,
            InventoryLoader inventoryLoader,
            Map<HeroRarity, RarityConfig> rarityConfigs,
            String currencyEmoji,
            int commissionPercent,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/sell"), "выставить карточку на продажу.",
                tokenGenerator, callbackCodec, messages);
        this.presenter = new SellPresenter(
                inventoryLoader, rarityConfigs, currencyEmoji, commissionPercent);
        this.machine = new SellTransitions(
                marketService, heroRepository, presenter, messages).build();
        this.parser = new SellEventParser();
    }

    @Override
    protected StateMachine<SellState, SellEvent, SellData, CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<SellState, SellEvent, SellData> parser() {
        return parser;
    }

    @Override
    protected SellState initialState() {
        return SellState.SELECT_CARD;
    }

    @Override
    protected SellData initialData() {
        return new SellData(1, null, null, 0, 0);
    }

    @Override
    protected List<Outgoing> prompt(SellState state, SellData data, CommandRuntime runtime) {
        return switch (state) {
            case SELECT_CARD -> presenter.selection(data, runtime);
            case AWAIT_PRICE -> hero(runtime, data)
                    .map(hero -> presenter.price(data, hero, runtime))
                    .orElseGet(() -> presenter.selection(data.withPage(1), runtime));
            case CONFIRM -> hero(runtime, data)
                    .filter(ignored -> data.price() != null)
                    .map(hero -> presenter.confirmation(data, hero, runtime))
                    .orElseGet(() -> presenter.selection(data.withPage(1), runtime));
        };
    }

    private Optional<Hero> hero(CommandRuntime runtime, SellData data) {
        return presenter.hero(runtime.userId(), data.heroId());
    }
}
