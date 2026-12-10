package com.avengers.cardgame.command.commands.inventory;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.presentation.InventoryItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария просмотра инвентаря.
 */
public final class InventoryTransitions {

    private final InventoryPresenter presenter;

    public InventoryTransitions(InventoryPresenter presenter) {
        this.presenter = presenter;
    }

    public StateMachine<InventoryState, InventoryEvent, InventoryData,
            CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<InventoryState, InventoryEvent, InventoryData,
                CommandRuntime, Outgoing>()
                .from(InventoryState.BROWSING)
                    .on(InventoryEvent.Page.class, (state, data, event, runtime) -> {
                        InventoryData updated = new InventoryData(event.page());
                        return new TransitionResult<>(
                                Optional.of(InventoryState.BROWSING), updated,
                                presenter.page(updated, runtime));
                    })
                    .on(InventoryEvent.Back.class, (state, data, event, runtime) ->
                            new TransitionResult<>(
                                    Optional.of(InventoryState.BROWSING), data,
                                    presenter.page(data, runtime)))
                    .on(InventoryEvent.Card.class, (state, data, event, runtime) -> {
                        Optional<InventoryItem> item =
                                presenter.item(runtime.userId(), event.heroId());
                        if (item.isEmpty()) {
                            List<Outgoing> effects = new ArrayList<>();
                            effects.addAll(presenter.cardNotInCollection(runtime));
                            effects.addAll(presenter.page(data, runtime));
                            return new TransitionResult<>(
                                    Optional.of(InventoryState.BROWSING), data, effects);
                        }
                        return new TransitionResult<>(
                                Optional.of(InventoryState.BROWSING), data,
                                presenter.card(item.get(), runtime));
                    })
                .build();
    }
}
