package com.avengers.cardgame.command.commands.promo;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.presentation.PromoRewardRenderer;
import com.avengers.cardgame.service.PromoService;

import java.util.List;
import java.util.Objects;

/**
 * Команда /promo: запрашивает код отдельным сообщением и активирует промокод.
 */
public final class PromoCommand extends StatefulCommand<PromoState, PromoEvent, PromoData> {

    private final PromoPresenter presenter;
    private final StateMachine<PromoState, PromoEvent, PromoData,
            CommandRuntime, Outgoing> machine;
    private final EventParser<PromoState, PromoEvent, PromoData> parser;

    /**
     * @param promoService  сервис промокодов
     * @param tokenGenerator генератор токенов
     * @param callbackCodec кодек callback-ов
     * @param messages      общие сообщения
     * @param currencyEmoji эмодзи валюты
     * @param shardsEmoji   эмодзи кусочков
     */
    public PromoCommand(
            PromoService promoService,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages,
            String currencyEmoji,
            String shardsEmoji
    ) {
        super(new CommandName("/promo"), "активировать промокод.",
                tokenGenerator, callbackCodec, messages);
        Objects.requireNonNull(promoService, "Promo service must not be null");
        PromoRewardRenderer rewardRenderer = new PromoRewardRenderer(
                currencyEmoji, shardsEmoji);
        this.presenter = new PromoPresenter(currencyEmoji, shardsEmoji, rewardRenderer);
        this.machine = new PromoTransitions(promoService, presenter).build();
        this.parser = new PromoEventParser();
    }

    @Override
    protected StateMachine<PromoState, PromoEvent, PromoData,
            CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<PromoState, PromoEvent, PromoData> parser() {
        return parser;
    }

    @Override
    protected PromoState initialState() {
        return PromoState.AWAIT_CODE;
    }

    @Override
    protected PromoData initialData() {
        return new PromoData();
    }

    @Override
    protected List<Outgoing> prompt(PromoState state, PromoData data, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(), presenter.prompt()));
    }
}
