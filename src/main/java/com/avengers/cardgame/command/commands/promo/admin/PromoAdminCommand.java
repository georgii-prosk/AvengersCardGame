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
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.PromoService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Команда /promo_admin: список промокодов и переключение их активности.
 */
public final class PromoAdminCommand extends StatefulCommand<
        PromoAdminState, PromoAdminEvent, PromoAdminData> {

    private final PromoService promoService;
    private final AdminAccess adminAccess;
    private final PromoAdminPresenter presenter;
    private final StateMachine<PromoAdminState, PromoAdminEvent, PromoAdminData,
            CommandRuntime, Outgoing> machine;
    private final EventParser<PromoAdminState, PromoAdminEvent, PromoAdminData> parser;

    /**
     * @param promoService  сервис промокодов
     * @param adminAccess   проверка администратора
     * @param tokenGenerator генератор токенов
     * @param callbackCodec кодек callback-ов
     * @param messages      общие сообщения
     */
    public PromoAdminCommand(
            PromoService promoService,
            AdminAccess adminAccess,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/promo_admin"), "управление промокодами (только админ).",
                tokenGenerator, callbackCodec, messages);
        this.promoService = Objects.requireNonNull(promoService,
                "Promo service must not be null");
        this.adminAccess = Objects.requireNonNull(adminAccess,
                "Admin access must not be null");
        this.presenter = new PromoAdminPresenter();
        this.machine = new PromoAdminTransitions(promoService, presenter).build();
        this.parser = new PromoAdminEventParser();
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
    protected StateMachine<PromoAdminState, PromoAdminEvent, PromoAdminData,
            CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<PromoAdminState, PromoAdminEvent, PromoAdminData> parser() {
        return parser;
    }

    @Override
    protected PromoAdminState initialState() {
        return PromoAdminState.SHOW_LIST;
    }

    @Override
    protected PromoAdminData initialData() {
        return new PromoAdminData();
    }

    @Override
    protected List<Outgoing> prompt(
            PromoAdminState state,
            PromoAdminData data,
            CommandRuntime runtime
    ) {
        return List.of(new Outgoing(runtime.chatId(),
                presenter.list(promoService.list(), runtime)));
    }

    @Override
    protected List<Outgoing> cancelEffects(CommandContext ctx) {
        return List.of();
    }
}
