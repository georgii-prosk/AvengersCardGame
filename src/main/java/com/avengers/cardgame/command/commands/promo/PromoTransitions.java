package com.avengers.cardgame.command.commands.promo;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.service.PromoService;

import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария активации промокода.
 */
public final class PromoTransitions {

    private final PromoService promoService;
    private final PromoPresenter presenter;

    /**
     * @param promoService сервис промокодов
     * @param presenter    презентер сценария
     */
    public PromoTransitions(PromoService promoService, PromoPresenter presenter) {
        this.promoService = promoService;
        this.presenter = presenter;
    }

    /**
     * Собирает автомат сценария.
     *
     * @return автомат
     */
    public StateMachine<PromoState, PromoEvent, PromoData, CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<PromoState, PromoEvent, PromoData,
                CommandRuntime, Outgoing>()
                .from(PromoState.AWAIT_CODE)
                    .on(PromoEvent.class, (state, data, event, runtime) ->
                            activate(data, event, runtime))
                .build();
    }

    private TransitionResult<PromoState, PromoData, Outgoing> activate(
            PromoData data,
            PromoEvent event,
            CommandRuntime runtime
    ) {
        try {
            PromoActivationResult result =
                    promoService.activate(runtime.userId(), event.code());
            return new TransitionResult<>(
                    Optional.empty(), data,
                    List.of(new Outgoing(runtime.chatId(),
                            presenter.activated(result))));
        } catch (PromoCodeNotFoundException exception) {
            return retry(data, runtime, "Промокод не найден.");
        } catch (PromoAlreadyActivatedException exception) {
            return retry(data, runtime, "Вы уже активировали этот промокод.");
        } catch (PromoCodeUnavailableException exception) {
            return retry(data, runtime, presenter.unavailable(exception.reason()).text());
        } catch (InvalidPromoException exception) {
            return retry(data, runtime, "Некорректный промокод.");
        } catch (UserNotFoundException exception) {
            return retry(data, runtime,
                    "Пользователь не найден. Начните с /start.");
        }
    }

    private TransitionResult<PromoState, PromoData, Outgoing> retry(
            PromoData data,
            CommandRuntime runtime,
            String errorText
    ) {
        return new TransitionResult<>(
                Optional.of(PromoState.AWAIT_CODE), data,
                List.of(new Outgoing(runtime.chatId(), presenter.error(errorText)),
                        new Outgoing(runtime.chatId(), presenter.prompt())));
    }
}
