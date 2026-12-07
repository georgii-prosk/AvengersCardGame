package com.avengers.cardgame.command.commands.disassemble;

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
import com.avengers.cardgame.service.CardService;

import java.util.Map;
import java.util.Optional;

/**
 * Команда /disassemble: выбор карточки, количества и подтверждение.
 */
public final class DisassembleCommand extends StatefulCommand<
        DisassembleState, DisassembleEvent, DisassembleData> {

    private final DisassemblePresenter presenter;
    private final StateMachine<DisassembleState, DisassembleEvent, DisassembleData,
            CommandRuntime, Outgoing> machine;
    private final EventParser<DisassembleState, DisassembleEvent, DisassembleData> parser;

    public DisassembleCommand(
            CardService cardService,
            InventoryLoader inventoryLoader,
            String shardsEmoji,
            Map<HeroRarity, RarityConfig> rarityConfigs,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/disassemble"), "разобрать карточки на кусочки.",
                tokenGenerator, callbackCodec, messages);
        this.presenter = new DisassemblePresenter(
                inventoryLoader, rarityConfigs, shardsEmoji);
        this.machine = new DisassembleTransitions(cardService, presenter, messages).build();
        this.parser = new DisassembleEventParser();
    }

    @Override
    protected StateMachine<DisassembleState, DisassembleEvent, DisassembleData,
            CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<DisassembleState, DisassembleEvent, DisassembleData> parser() {
        return parser;
    }

    @Override
    protected DisassembleState initialState() {
        return DisassembleState.SELECT_CARD;
    }

    @Override
    protected DisassembleData initialData() {
        return new DisassembleData(1, null, null, 0);
    }

    @Override
    protected List<Outgoing> prompt(
            DisassembleState state, DisassembleData data, CommandRuntime runtime
    ) {
        return switch (state) {
            case SELECT_CARD -> presenter.selection(data, runtime);
            case AWAIT_QUANTITY -> hero(runtime, data)
                    .map(hero -> presenter.quantity(hero, data.available(), runtime))
                    .orElseGet(() -> presenter.selection(data.withPage(1), runtime));
            case CONFIRM -> hero(runtime, data)
                    .filter(ignored -> data.quantity() != null)
                    .map(hero -> presenter.confirmation(data, hero, runtime))
                    .orElseGet(() -> presenter.selection(data.withPage(1), runtime));
        };
    }

    private Optional<Hero> hero(CommandRuntime runtime, DisassembleData data) {
        return presenter.hero(runtime.userId(), data.heroId());
    }
}
