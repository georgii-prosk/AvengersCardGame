package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.InvalidPromoDraftStageException;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoDraftNotFoundException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.service.PromoDraftService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов мастера создания промокода.
 */
public final class PromoCreateTransitions {

    private final PromoDraftService promoDraftService;
    private final PromoRewardParser rewardParser;
    private final PromoCreatePresenter presenter;
    private final CommandMessages messages;

    /**
     * @param promoDraftService сервис черновиков
     * @param rewardParser      разборщик наград
     * @param presenter         презентер
     * @param messages          общие сообщения
     */
    public PromoCreateTransitions(
            PromoDraftService promoDraftService,
            PromoRewardParser rewardParser,
            PromoCreatePresenter presenter,
            CommandMessages messages
    ) {
        this.promoDraftService = promoDraftService;
        this.rewardParser = rewardParser;
        this.presenter = presenter;
        this.messages = messages;
    }

    /**
     * Собирает автомат сценария.
     *
     * @return автомат
     */
    public StateMachine<PromoCreateState, PromoCreateEvent, PromoCreateData,
            CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<PromoCreateState, PromoCreateEvent, PromoCreateData,
                CommandRuntime, Outgoing>()
                .from(PromoCreateState.AWAIT_CODE)
                    .on(PromoCreateEvent.Value.class, (state, data, event, runtime) ->
                            onCode(data, event, runtime))
                    .on(PromoCreateEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(PromoCreateState.AWAIT_LIMIT)
                    .on(PromoCreateEvent.Value.class, (state, data, event, runtime) ->
                            onLimit(data, event, runtime))
                    .on(PromoCreateEvent.Back.class, (state, data, event, runtime) ->
                            next(PromoCreateState.AWAIT_CODE, data, runtime))
                    .on(PromoCreateEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(PromoCreateState.AWAIT_EXPIRY)
                    .on(PromoCreateEvent.Value.class, (state, data, event, runtime) ->
                            onExpiry(data, event, runtime))
                    .on(PromoCreateEvent.Back.class, (state, data, event, runtime) ->
                            back(PromoCreateState.AWAIT_LIMIT, data, runtime))
                    .on(PromoCreateEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(PromoCreateState.AWAIT_REWARD)
                    .on(PromoCreateEvent.Value.class, (state, data, event, runtime) ->
                            onReward(data, event, runtime))
                    .on(PromoCreateEvent.Finish.class, (state, data, event, runtime) ->
                            finish(data, runtime))
                    .on(PromoCreateEvent.Back.class, (state, data, event, runtime) ->
                            back(PromoCreateState.AWAIT_EXPIRY, data, runtime))
                    .on(PromoCreateEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(PromoCreateState.CONFIRM)
                    .on(PromoCreateEvent.Confirm.class, (state, data, event, runtime) ->
                            confirm(data, runtime))
                    .on(PromoCreateEvent.Back.class, (state, data, event, runtime) ->
                            back(PromoCreateState.AWAIT_REWARD, data, runtime))
                    .on(PromoCreateEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                    .on(PromoCreateEvent.Value.class, (state, data, event, runtime) ->
                            retry(PromoCreateState.CONFIRM, data, runtime,
                                    "Нажмите кнопку «Создать» или «Отмена»."))
                .build();
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> onCode(
            PromoCreateData data,
            PromoCreateEvent.Value event,
            CommandRuntime runtime
    ) {
        try {
            promoDraftService.start(runtime.userId(), event.value());
            return next(PromoCreateState.AWAIT_LIMIT, data, runtime);
        } catch (InvalidPromoException exception) {
            return retry(PromoCreateState.AWAIT_CODE, data, runtime,
                    "Некорректный код. Используйте 4-32 символа A-Z, 0-9, _.");
        } catch (PromoCodeAlreadyExistsException exception) {
            return retry(PromoCreateState.AWAIT_CODE, data, runtime,
                    "Промокод с таким кодом уже существует.");
        }
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> onLimit(
            PromoCreateData data,
            PromoCreateEvent.Value event,
            CommandRuntime runtime
    ) {
        try {
            int limit = Integer.parseInt(event.value());
            promoDraftService.setLimit(runtime.userId(), limit);
            return next(PromoCreateState.AWAIT_EXPIRY, data, runtime);
        } catch (NumberFormatException exception) {
            return retry(PromoCreateState.AWAIT_LIMIT, data, runtime,
                    "Лимит должен быть целым числом.");
        } catch (InvalidPromoException exception) {
            return retry(PromoCreateState.AWAIT_LIMIT, data, runtime,
                    "Лимит не может быть отрицательным.");
        } catch (InvalidPromoDraftStageException | PromoDraftNotFoundException exception) {
            return retry(PromoCreateState.AWAIT_LIMIT, data, runtime, messages.error());
        }
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> onExpiry(
            PromoCreateData data,
            PromoCreateEvent.Value event,
            CommandRuntime runtime
    ) {
        LocalDate expiresOn;
        try {
            expiresOn = "-".equals(event.value())
                    ? null
                    : LocalDate.parse(event.value());
        } catch (DateTimeParseException exception) {
            return retry(PromoCreateState.AWAIT_EXPIRY, data, runtime,
                    "Дата должна быть в формате YYYY-MM-DD.");
        }
        try {
            promoDraftService.setExpiry(runtime.userId(), expiresOn);
            return next(PromoCreateState.AWAIT_REWARD, data, runtime);
        } catch (InvalidPromoDraftStageException | PromoDraftNotFoundException exception) {
            return retry(PromoCreateState.AWAIT_EXPIRY, data, runtime, messages.error());
        }
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> onReward(
            PromoCreateData data,
            PromoCreateEvent.Value event,
            CommandRuntime runtime
    ) {
        try {
            promoDraftService.addReward(runtime.userId(), rewardParser.parse(event.value()));
            return next(PromoCreateState.AWAIT_REWARD, data, runtime);
        } catch (InvalidPromoException exception) {
            return retry(PromoCreateState.AWAIT_REWARD, data, runtime,
                    exception.getMessage());
        } catch (InvalidPromoDraftStageException | PromoDraftNotFoundException exception) {
            return retry(PromoCreateState.AWAIT_REWARD, data, runtime, messages.error());
        }
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> finish(
            PromoCreateData data,
            CommandRuntime runtime
    ) {
        try {
            promoDraftService.finish(runtime.userId());
            return next(PromoCreateState.CONFIRM, data, runtime);
        } catch (InvalidPromoException exception) {
            return retry(PromoCreateState.AWAIT_REWARD, data, runtime,
                    "Добавьте хотя бы одну награду.");
        } catch (InvalidPromoDraftStageException | PromoDraftNotFoundException exception) {
            return retry(PromoCreateState.AWAIT_REWARD, data, runtime, messages.error());
        }
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> confirm(
            PromoCreateData data,
            CommandRuntime runtime
    ) {
        try {
            PromoCode promoCode = promoDraftService.confirm(runtime.userId());
            return new TransitionResult<>(
                    Optional.empty(), data,
                    List.of(new Outgoing(runtime.chatId(),
                            new Message("✅ Промокод " + promoCode.code() + " создан."))));
        } catch (InvalidPromoDraftStageException | InvalidPromoException
                 | PromoCodeAlreadyExistsException | PromoDraftNotFoundException exception) {
            return retry(PromoCreateState.CONFIRM, data, runtime,
                    "Не удалось создать промокод. Проверьте данные и попробуйте снова.");
        }
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> cancel(
            PromoCreateData data,
            CommandRuntime runtime
    ) {
        promoDraftService.cancel(runtime.userId());
        return new TransitionResult<>(
                Optional.empty(), data,
                List.of(new Outgoing(runtime.chatId(),
                        new Message(messages.cancelled()))));
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> back(
            PromoCreateState state,
            PromoCreateData data,
            CommandRuntime runtime
    ) {
        try {
            promoDraftService.back(runtime.userId());
            return next(state, data, runtime);
        } catch (InvalidPromoDraftStageException | PromoDraftNotFoundException exception) {
            return retry(state, data, runtime, "Вернуться назад нельзя.");
        }
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> next(
            PromoCreateState state,
            PromoCreateData data,
            CommandRuntime runtime
    ) {
        return new TransitionResult<>(
                Optional.of(state), data,
                List.of(new Outgoing(runtime.chatId(),
                        presenter.prompt(state, runtime.userId(), runtime))));
    }

    private TransitionResult<PromoCreateState, PromoCreateData, Outgoing> retry(
            PromoCreateState state,
            PromoCreateData data,
            CommandRuntime runtime,
            String errorText
    ) {
        return new TransitionResult<>(
                Optional.of(state), data,
                List.of(new Outgoing(runtime.chatId(), new Message(errorText)),
                        new Outgoing(runtime.chatId(),
                                presenter.prompt(state, runtime.userId(), runtime))));
    }
}
