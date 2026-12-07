package com.avengers.cardgame.command.commands.disassemble;

import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.presentation.InventoryItem;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.DisassembleResult;

import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария разбора.
 */
public final class DisassembleTransitions {

    private final CardService cardService;
    private final DisassemblePresenter presenter;
    private final CommandMessages messages;

    public DisassembleTransitions(
            CardService cardService,
            DisassemblePresenter presenter,
            CommandMessages messages
    ) {
        this.cardService = cardService;
        this.presenter = presenter;
        this.messages = messages;
    }

    public StateMachine<DisassembleState, DisassembleEvent, DisassembleData,
            CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<DisassembleState, DisassembleEvent, DisassembleData,
                CommandRuntime, Outgoing>()
                .from(DisassembleState.SELECT_CARD)
                    .on(DisassembleEvent.Page.class, (state, data, event, runtime) -> {
                        DisassembleData updated = data.withPage(event.page());
                        return new TransitionResult<>(
                                Optional.of(DisassembleState.SELECT_CARD), updated,
                                presenter.selection(updated, runtime));
                    })
                    .on(DisassembleEvent.Pick.class, (state, data, event, runtime) -> {
                        Optional<InventoryItem> item =
                                presenter.item(runtime.userId(), event.heroId());
                        if (item.isEmpty()) {
                            return new TransitionResult<>(
                                    Optional.of(DisassembleState.SELECT_CARD), data,
                                    List.of(presenter.cardNotInCollection(runtime).getFirst(),
                                            presenter.selection(data, runtime).getFirst()));
                        }

                        DisassembleData updated = data.withHero(
                                item.get().hero().id(), item.get().count());
                        return new TransitionResult<>(
                                Optional.of(DisassembleState.AWAIT_QUANTITY), updated,
                                presenter.quantity(item.get().hero(), item.get().count(), runtime));
                    })
                    .on(DisassembleEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(DisassembleState.AWAIT_QUANTITY)
                    .on(DisassembleEvent.Quantity.class, (state, data, event, runtime) -> {
                        Optional<Hero> hero = presenter.hero(runtime.userId(), data.heroId());
                        if (hero.isEmpty()) {
                            DisassembleData updated = data.withPage(1);
                            return new TransitionResult<>(
                                    Optional.of(DisassembleState.SELECT_CARD), updated,
                                    presenter.selection(updated, runtime));
                        }

                        Optional<Integer> quantity = parseQuantity(event.value(), data.available());
                        if (quantity.isEmpty() || quantity.get() <= 0
                                || quantity.get() > data.available()) {
                            return new TransitionResult<>(
                                    Optional.of(DisassembleState.AWAIT_QUANTITY), data,
                                    List.of(presenter.invalidQuantity(runtime).getFirst(),
                                            presenter.quantity(hero.get(), data.available(), runtime)
                                                    .getFirst()));
                        }

                        DisassembleData updated = data.withQuantity(quantity.get());
                        return new TransitionResult<>(
                                Optional.of(DisassembleState.CONFIRM), updated,
                                presenter.confirmation(updated, hero.get(), runtime));
                    })
                    .on(DisassembleEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .from(DisassembleState.CONFIRM)
                    .on(DisassembleEvent.Confirm.class, (state, data, event, runtime) -> {
                        try {
                            DisassembleResult result = cardService.disassemble(
                                    runtime.userId(), event.heroId(), event.quantity());
                            return new TransitionResult<>(
                                    Optional.empty(), data,
                                    presenter.result(result, runtime));
                        } catch (NotEnoughCardsException exception) {
                            String heroName = presenter.hero(runtime.userId(), data.heroId())
                                    .map(Hero::name)
                                    .orElse("этой карточки");
                            return new TransitionResult<>(
                                    Optional.of(DisassembleState.CONFIRM), data,
                                    presenter.notEnoughCards(
                                            heroName, exception.available(), runtime));
                        } catch (AppException exception) {
                            return new TransitionResult<>(
                                    Optional.of(DisassembleState.CONFIRM), data,
                                    List.of(new Outgoing(runtime.chatId(),
                                            new Message(messages.error()))));
                        }
                    })
                    .on(DisassembleEvent.Cancel.class, (state, data, event, runtime) ->
                            cancel(data, runtime))
                .build();
    }

    private Optional<Integer> parseQuantity(String value, int available) {
        if ("all".equalsIgnoreCase(value)) {
            return Optional.of(available);
        }
        try {
            return Optional.of(Integer.parseInt(value));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private TransitionResult<DisassembleState, DisassembleData, Outgoing> cancel(
            DisassembleData data, CommandRuntime runtime
    ) {
        return new TransitionResult<>(
                Optional.empty(), data,
                List.of(new Outgoing(runtime.chatId(), new Message(messages.cancelled()))));
    }
}
