package com.avengers.cardgame.command.commands.inventory;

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
import com.avengers.cardgame.presentation.InventoryLoader;

/**
 * Команда /inventory с пагинацией и просмотром карточки.
 */
public final class InventoryCommand extends StatefulCommand<
        InventoryState, InventoryEvent, InventoryData> {

    private final InventoryPresenter presenter;
    private final StateMachine<InventoryState, InventoryEvent, InventoryData,
            CommandRuntime, Outgoing> machine;
    private final EventParser<InventoryState, InventoryEvent, InventoryData> parser;

    public InventoryCommand(
            InventoryLoader inventoryLoader,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/inventory"), "показать твою коллекцию карточек.",
                tokenGenerator, callbackCodec, messages);
        this.presenter = new InventoryPresenter(inventoryLoader);
        this.machine = new InventoryTransitions(presenter).build();
        this.parser = new InventoryEventParser();
    }

    @Override
    protected StateMachine<InventoryState, InventoryEvent, InventoryData,
            CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<InventoryState, InventoryEvent, InventoryData> parser() {
        return parser;
    }

    @Override
    protected InventoryState initialState() {
        return InventoryState.BROWSING;
    }

    @Override
    protected InventoryData initialData() {
        return new InventoryData(1);
    }

    @Override
    protected List<Outgoing> prompt(
            InventoryState state, InventoryData data, CommandRuntime runtime
    ) {
        return presenter.page(data, runtime);
    }
}
