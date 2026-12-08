package com.avengers.cardgame.command.commands.deck;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.DeckService;

import java.util.List;

/**
 * Команда /deck: настройка боевой колоды из трёх карточек.
 */
public final class DeckCommand extends StatefulCommand<DeckState, DeckEvent, DeckData> {

    private final DeckPresenter presenter;
    private final StateMachine<DeckState, DeckEvent, DeckData,
            CommandRuntime, Outgoing> machine;
    private final EventParser<DeckState, DeckEvent, DeckData> parser;

    /**
     * @param deckService    сервис колод
     * @param heroRepository репозиторий героев
     * @param tokenGenerator генератор токенов
     * @param callbackCodec  кодек callback-ов
     * @param messages       общие сообщения
     */
    public DeckCommand(
            DeckService deckService,
            HeroRepository heroRepository,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/deck"), "настроить колоду для боёв.",
                tokenGenerator, callbackCodec, messages);
        this.presenter = new DeckPresenter(deckService, heroRepository);
        this.machine = new DeckTransitions(deckService, presenter).build();
        this.parser = new DeckEventParser();
    }

    @Override
    protected StateMachine<DeckState, DeckEvent, DeckData,
            CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<DeckState, DeckEvent, DeckData> parser() {
        return parser;
    }

    @Override
    protected DeckState initialState() {
        return DeckState.BROWSING;
    }

    @Override
    protected DeckData initialData() {
        return DeckData.initial();
    }

    @Override
    protected List<Outgoing> prompt(DeckState state, DeckData data, CommandRuntime runtime) {
        return switch (state) {
            case BROWSING -> presenter.deck(runtime.userId(), runtime);
            case CHOOSING_CARD -> presenter.cards(
                    runtime.userId(), data.slot(), data.page(), runtime);
        };
    }
}
