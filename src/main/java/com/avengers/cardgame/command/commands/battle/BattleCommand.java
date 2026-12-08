package com.avengers.cardgame.command.commands.battle;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.service.BattleService;

import java.util.List;
import java.util.Objects;

/**
 * Команда /battle: PvP, выбор соперника и бои с ботами.
 */
public final class BattleCommand extends StatefulCommand<
        BattleState, BattleEvent, BattleData> {

    private final BattlePresenter presenter;
    private final StateMachine<BattleState, BattleEvent, BattleData,
            CommandRuntime, Outgoing> machine;
    private final EventParser<BattleState, BattleEvent, BattleData> parser;

    /**
     * @param battleService сервис боёв
     * @param botLevels     настроенные уровни ботов
     * @param renderer             рендерер отчётов
     * @param currencyEmoji        эмодзи валюты
     * @param dailyBotRewardLimit  суточный лимит награждаемых побед над ботами
     * @param tokenGenerator       генератор токенов
     * @param callbackCodec        кодек callback-ов
     * @param messages             общие сообщения
     */
    public BattleCommand(
            BattleService battleService,
            List<BotLevelConfig> botLevels,
            BattleRenderer renderer,
            String currencyEmoji,
            int dailyBotRewardLimit,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/battle"), "сразиться с игроком или ботом.",
                tokenGenerator, callbackCodec, messages);
        this.presenter = new BattlePresenter(
                battleService, botLevels, renderer, currencyEmoji, dailyBotRewardLimit);
        this.machine = new BattleTransitions(
                Objects.requireNonNull(battleService, "Battle service must not be null"),
                botLevels,
                presenter).build();
        this.parser = new BattleEventParser();
    }

    @Override
    protected StateMachine<BattleState, BattleEvent, BattleData,
            CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<BattleState, BattleEvent, BattleData> parser() {
        return parser;
    }

    @Override
    protected BattleState initialState() {
        return BattleState.MENU;
    }

    @Override
    protected BattleData initialData() {
        return BattleData.initial();
    }

    @Override
    protected List<Outgoing> prompt(BattleState state, BattleData data, CommandRuntime runtime) {
        return switch (state) {
            case MENU -> presenter.menu(runtime.userId(), runtime);
            case OPPONENTS -> presenter.opponents(
                    runtime.userId(), data.opponentsPage(), runtime);
            case BOT_LEVELS -> presenter.botLevels(runtime);
            case CONFIRM_BOT -> data.botPreview() == null
                    ? presenter.menu(runtime.userId(), runtime)
                    : presenter.botPreview(data.botPreview(), runtime);
        };
    }
}
