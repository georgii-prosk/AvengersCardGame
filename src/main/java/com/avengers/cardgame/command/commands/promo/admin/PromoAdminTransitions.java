package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.service.PromoService;

import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов админского списка промокодов.
 */
public final class PromoAdminTransitions {

    private final PromoService promoService;
    private final PromoAdminPresenter presenter;

    /**
     * @param promoService сервис промокодов
     * @param presenter    презентер
     */
    public PromoAdminTransitions(PromoService promoService, PromoAdminPresenter presenter) {
        this.promoService = promoService;
        this.presenter = presenter;
    }

    /**
     * Собирает автомат сценария.
     *
     * @return автомат
     */
    public StateMachine<PromoAdminState, PromoAdminEvent, PromoAdminData,
            CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<PromoAdminState, PromoAdminEvent, PromoAdminData,
                CommandRuntime, Outgoing>()
                .from(PromoAdminState.SHOW_LIST)
                    .on(PromoAdminEvent.Toggle.class, (state, data, event, runtime) ->
                            toggle(data, event, runtime))
                    .on(PromoAdminEvent.Refresh.class, (state, data, event, runtime) ->
                            refresh(data, runtime))
                .build();
    }

    private TransitionResult<PromoAdminState, PromoAdminData, Outgoing> toggle(
            PromoAdminData data,
            PromoAdminEvent.Toggle event,
            CommandRuntime runtime
    ) {
        List<PromoCode> promoCodes = promoService.list();
        PromoCode target = promoCodes.stream()
                .filter(promoCode -> promoCode.code().equals(event.code()))
                .findFirst()
                .orElse(null);
        if (target == null) {
            return new TransitionResult<>(
                    Optional.of(PromoAdminState.SHOW_LIST), data,
                    List.of(new Outgoing(runtime.chatId(),
                                    new Message("Промокод не найден.")),
                            new Outgoing(runtime.chatId(),
                                    presenter.list(promoCodes, runtime))));
        }
        try {
            promoService.setActive(target.code(), !target.active());
            return list(data, runtime);
        } catch (PromoCodeNotFoundException exception) {
            return new TransitionResult<>(
                    Optional.of(PromoAdminState.SHOW_LIST), data,
                    List.of(new Outgoing(runtime.chatId(),
                                    new Message("Промокод не найден.")),
                            new Outgoing(runtime.chatId(),
                                    presenter.list(promoService.list(), runtime))));
        }
    }

    private TransitionResult<PromoAdminState, PromoAdminData, Outgoing> refresh(
            PromoAdminData data,
            CommandRuntime runtime
    ) {
        return list(data, runtime);
    }

    private TransitionResult<PromoAdminState, PromoAdminData, Outgoing> list(
            PromoAdminData data,
            CommandRuntime runtime
    ) {
        return new TransitionResult<>(
                Optional.of(PromoAdminState.SHOW_LIST), data,
                List.of(new Outgoing(runtime.chatId(),
                        presenter.list(promoService.list(), runtime))));
    }
}
