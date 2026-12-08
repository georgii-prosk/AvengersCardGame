package com.avengers.cardgame.command.commands.deck;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.InvalidDeckSlotException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.service.DeckService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария настройки колоды.
 */
public final class DeckTransitions {

    private final DeckService deckService;
    private final DeckPresenter presenter;

    /**
     * @param deckService сервис колод
     * @param presenter   презентер сценария
     */
    public DeckTransitions(DeckService deckService, DeckPresenter presenter) {
        this.deckService = deckService;
        this.presenter = presenter;
    }

    /**
     * Собирает автомат сценария.
     *
     * @return автомат
     */
    public StateMachine<DeckState, DeckEvent, DeckData,
            CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<DeckState, DeckEvent, DeckData,
                CommandRuntime, Outgoing>()
                .from(DeckState.BROWSING)
                    .on(DeckEvent.SelectSlot.class, (state, data, event, runtime) ->
                            selectSlot(event.slot(), runtime))
                    .on(DeckEvent.ClearSlot.class, (state, data, event, runtime) ->
                            clearSlot(event.slot(), runtime))
                    .on(DeckEvent.Back.class, (state, data, event, runtime) ->
                            browsing(runtime))
                .from(DeckState.CHOOSING_CARD)
                    .on(DeckEvent.PickCard.class, (state, data, event, runtime) ->
                            pickCard(data, event.heroId(), runtime))
                    .on(DeckEvent.Page.class, (state, data, event, runtime) ->
                            page(data, event.page(), runtime))
                    .on(DeckEvent.ClearSlot.class, (state, data, event, runtime) ->
                            clearSlot(event.slot(), runtime))
                    .on(DeckEvent.Back.class, (state, data, event, runtime) ->
                            browsing(runtime))
                .build();
    }

    private TransitionResult<DeckState, DeckData, Outgoing> selectSlot(
            int slot, CommandRuntime runtime
    ) {
        if (slot < 1 || slot > Deck.SLOT_COUNT) {
            return fail(DeckState.BROWSING, DeckData.initial(), runtime,
                    "Некорректный номер слота.");
        }
        DeckData data = DeckData.initial().withSlot(slot);
        return new TransitionResult<>(
                Optional.of(DeckState.CHOOSING_CARD), data,
                presenter.cards(runtime.userId(), slot, 1, runtime));
    }

    private TransitionResult<DeckState, DeckData, Outgoing> clearSlot(
            int slot, CommandRuntime runtime
    ) {
        try {
            deckService.clearSlot(runtime.userId(), slot);
            return browsing(runtime);
        } catch (InvalidDeckSlotException exception) {
            return fail(DeckState.BROWSING, DeckData.initial(), runtime,
                    "Некорректный номер слота.");
        } catch (UserNotFoundException exception) {
            return fail(DeckState.BROWSING, DeckData.initial(), runtime,
                    "Пользователь не найден. Начните с /start.");
        }
    }

    private TransitionResult<DeckState, DeckData, Outgoing> pickCard(
            DeckData data, long heroId, CommandRuntime runtime
    ) {
        if (data.slot() < 1 || data.slot() > Deck.SLOT_COUNT) {
            return fail(DeckState.BROWSING, DeckData.initial(), runtime,
                    "Сначала выбери слот колоды.");
        }
        try {
            deckService.setSlot(runtime.userId(), data.slot(), heroId);
            return browsing(runtime);
        } catch (NotEnoughCardsException exception) {
            return fail(DeckState.CHOOSING_CARD, data, runtime,
                    "Эта карточка уже занята в колоде или недоступна.");
        } catch (InvalidDeckSlotException exception) {
            return fail(DeckState.BROWSING, DeckData.initial(), runtime,
                    "Некорректный номер слота.");
        } catch (UserNotFoundException exception) {
            return fail(DeckState.BROWSING, DeckData.initial(), runtime,
                    "Пользователь не найден. Начните с /start.");
        }
    }

    private TransitionResult<DeckState, DeckData, Outgoing> page(
            DeckData data, int page, CommandRuntime runtime
    ) {
        if (page <= 0) {
            return fail(DeckState.CHOOSING_CARD, data, runtime,
                    "Некорректный номер страницы.");
        }
        DeckData updated = data.withPage(page);
        return new TransitionResult<>(
                Optional.of(DeckState.CHOOSING_CARD), updated,
                presenter.cards(runtime.userId(), updated.slot(), page, runtime));
    }

    private TransitionResult<DeckState, DeckData, Outgoing> browsing(CommandRuntime runtime) {
        DeckData data = DeckData.initial();
        return new TransitionResult<>(
                Optional.of(DeckState.BROWSING), data,
                presenter.deck(runtime.userId(), runtime));
    }

    private TransitionResult<DeckState, DeckData, Outgoing> fail(
            DeckState state, DeckData data, CommandRuntime runtime, String text
    ) {
        List<Outgoing> effects = new ArrayList<>();
        effects.add(presenter.error(runtime, text));
        effects.addAll(switch (state) {
            case BROWSING -> presenter.deck(runtime.userId(), runtime);
            case CHOOSING_CARD -> presenter.cards(
                    runtime.userId(), data.slot(), data.page(), runtime);
        });
        return new TransitionResult<>(Optional.of(state), data, effects);
    }
}
