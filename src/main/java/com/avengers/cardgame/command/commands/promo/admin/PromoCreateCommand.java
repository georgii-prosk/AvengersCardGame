package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.presentation.PromoRewardRenderer;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.PromoDraftService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Команда /promo_create: пошаговое создание промокода администратором.
 */
public final class PromoCreateCommand extends StatefulCommand<
        PromoCreateState, PromoCreateEvent, PromoCreateData> {

    private final PromoDraftService promoDraftService;
    private final AdminAccess adminAccess;
    private final PromoCreatePresenter presenter;
    private final StateMachine<PromoCreateState, PromoCreateEvent, PromoCreateData,
            CommandRuntime, Outgoing> machine;
    private final EventParser<PromoCreateState, PromoCreateEvent, PromoCreateData> parser;

    /**
     * @param promoDraftService сервис черновиков
     * @param adminAccess       проверка администратора
     * @param heroRepository    репозиторий героев
     * @param tokenGenerator    генератор токенов
     * @param callbackCodec     кодек callback-ов
     * @param messages          общие сообщения
     * @param currencyEmoji     эмодзи валюты
     * @param shardsEmoji       эмодзи кусочков
     */
    public PromoCreateCommand(
            PromoDraftService promoDraftService,
            AdminAccess adminAccess,
            HeroRepository heroRepository,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages,
            String currencyEmoji,
            String shardsEmoji
    ) {
        super(new CommandName("/promo_create"), "создать промокод (только админ).",
                tokenGenerator, callbackCodec, messages);
        this.promoDraftService = Objects.requireNonNull(promoDraftService,
                "Promo draft service must not be null");
        this.adminAccess = Objects.requireNonNull(adminAccess,
                "Admin access must not be null");
        PromoRewardRenderer rewardRenderer = new PromoRewardRenderer(
                currencyEmoji, shardsEmoji);
        this.presenter = new PromoCreatePresenter(promoDraftService, rewardRenderer);
        this.machine = new PromoCreateTransitions(
                promoDraftService,
                new PromoRewardParser(heroRepository),
                presenter,
                messages).build();
        this.parser = new PromoCreateEventParser();
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) throws AppException {
        if (!adminAccess.isAdmin(ctx.userId())) {
            return new CommandStart(
                    Optional.empty(),
                    List.of(new Outgoing(ctx.chatId(),
                            new Message("Недостаточно прав."))));
        }
        return super.start(ctx, args);
    }

    @Override
    protected StateMachine<PromoCreateState, PromoCreateEvent, PromoCreateData,
            CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<PromoCreateState, PromoCreateEvent, PromoCreateData> parser() {
        return parser;
    }

    @Override
    protected PromoCreateState initialState() {
        return PromoCreateState.AWAIT_CODE;
    }

    @Override
    protected PromoCreateData initialData() {
        return new PromoCreateData();
    }

    @Override
    protected List<Outgoing> prompt(
            PromoCreateState state,
            PromoCreateData data,
            CommandRuntime runtime
    ) {
        return List.of(new Outgoing(runtime.chatId(),
                presenter.prompt(state, runtime.userId(), runtime)));
    }

    @Override
    protected void cleanup(CommandContext ctx) {
        promoDraftService.cancel(ctx.userId());
    }

    @Override
    protected List<Outgoing> switchAwayEffects(CommandContext ctx) {
        return super.cancelEffects(ctx);
    }
}
