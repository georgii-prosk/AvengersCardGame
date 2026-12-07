package com.avengers.cardgame.command.commands.craft;

import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InsufficientShardsException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.CraftResult;

import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария крафта.
 */
public final class CraftTransitions {

    private final CardService cardService;
    private final CraftPresenter presenter;
    private final CommandMessages messages;

    public CraftTransitions(
            CardService cardService,
            CraftPresenter presenter,
            CommandMessages messages
    ) {
        this.cardService = cardService;
        this.presenter = presenter;
        this.messages = messages;
    }

    public StateMachine<CraftState, CraftEvent, CraftData, CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<CraftState, CraftEvent, CraftData, CommandRuntime, Outgoing>()
                .from(CraftState.SELECT_RARITY)
                    .on(CraftEvent.Rarity.class, (state, data, event, runtime) -> {
                        CraftData updated = new CraftData(event.rarity());
                        return new TransitionResult<>(
                                Optional.of(CraftState.CONFIRM), updated,
                                List.of(new Outgoing(runtime.chatId(),
                                        presenter.confirmation(
                                                event.rarity(),
                                                presenter.rarityConfig(event.rarity()),
                                                runtime))));
                    })
                    .on(CraftEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(CraftState.CONFIRM)
                    .on(CraftEvent.Confirm.class, (state, data, event, runtime) -> {
                        try {
                            CraftResult result = cardService.craft(
                                    runtime.userId(), event.rarity());
                            return new TransitionResult<>(
                                    Optional.empty(), data,
                                    presenter.success(result, runtime));
                        } catch (InsufficientShardsException exception) {
                            return new TransitionResult<>(
                                    Optional.of(CraftState.SELECT_RARITY), new CraftData(null),
                                    List.of(presenter.insufficientShards(exception, runtime).getFirst(),
                                            new Outgoing(runtime.chatId(),
                                                    presenter.menuOrError(runtime))));
                        } catch (AppException exception) {
                            return new TransitionResult<>(
                                    Optional.of(CraftState.CONFIRM), data,
                                    List.of(new Outgoing(runtime.chatId(),
                                            new Message(messages.error()))));
                        }
                    })
                    .on(CraftEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .build();
    }

    private TransitionResult<CraftState, CraftData, Outgoing> cancel(
            CraftData data, CommandRuntime runtime
    ) {
        return new TransitionResult<>(
                Optional.empty(), data,
                List.of(new Outgoing(runtime.chatId(), new Message(messages.cancelled()))));
    }
}
