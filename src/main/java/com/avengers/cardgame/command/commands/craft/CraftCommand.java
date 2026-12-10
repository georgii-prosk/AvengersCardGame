package com.avengers.cardgame.command.commands.craft;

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
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.UserService;

import java.util.Map;

/**
 * Команда /craft: выбор редкости, подтверждение и крафт.
 */
public final class CraftCommand extends StatefulCommand<CraftState, CraftEvent, CraftData> {

    private final CraftPresenter presenter;
    private final StateMachine<CraftState, CraftEvent, CraftData, CommandRuntime, Outgoing> machine;
    private final EventParser<CraftState, CraftEvent, CraftData> parser;

    public CraftCommand(
            UserService userService,
            CardService cardService,
            Map<HeroRarity, RarityConfig> rarityConfigs,
            String shardsEmoji,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/craft"), "скрафтить карточку выбранной редкости за кусочки.",
                tokenGenerator, callbackCodec, messages);
        this.presenter = new CraftPresenter(userService, rarityConfigs, shardsEmoji);
        this.machine = new CraftTransitions(cardService, presenter, messages).build();
        this.parser = new CraftEventParser();
    }

    @Override
    protected StateMachine<CraftState, CraftEvent, CraftData, CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<CraftState, CraftEvent, CraftData> parser() {
        return parser;
    }

    @Override
    protected CraftState initialState() {
        return CraftState.SELECT_RARITY;
    }

    @Override
    protected CraftData initialData() {
        return new CraftData(null);
    }

    @Override
    protected List<Outgoing> prompt(CraftState state, CraftData data, CommandRuntime runtime)
            throws AppException {
        if (state == CraftState.CONFIRM && data.rarity() != null) {
            return List.of(new Outgoing(runtime.chatId(),
                    presenter.confirmation(data.rarity(),
                            presenter.rarityConfig(data.rarity()), runtime)));
        }
        return List.of(new Outgoing(runtime.chatId(), presenter.menu(runtime)));
    }
}
