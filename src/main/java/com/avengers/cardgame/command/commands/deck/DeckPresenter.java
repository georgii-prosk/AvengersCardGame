package com.avengers.cardgame.command.commands.deck;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.presentation.DeckRenderer;
import com.avengers.cardgame.presentation.InventoryItem;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.DeckService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Формирует сообщения сценария настройки колоды.
 */
public final class DeckPresenter {

    private final DeckService deckService;
    private final HeroRepository heroRepository;
    private final DeckRenderer renderer = new DeckRenderer();

    /**
     * @param deckService    сервис колод
     * @param heroRepository репозиторий героев
     */
    public DeckPresenter(DeckService deckService, HeroRepository heroRepository) {
        this.deckService = Objects.requireNonNull(deckService, "Deck service must not be null");
        this.heroRepository = Objects.requireNonNull(heroRepository,
                "Hero repository must not be null");
    }

    /**
     * Показывает текущую колоду.
     *
     * @param userId  идентификатор игрока
     * @param runtime контекст выполнения
     * @return сообщение с колодой
     */
    public List<Outgoing> deck(long userId, CommandRuntime runtime) {
        Deck deck = deckService.getDeck(userId);
        List<Optional<Hero>> slots = new ArrayList<>(Deck.SLOT_COUNT);
        for (int slot = 1; slot <= Deck.SLOT_COUNT; slot++) {
            slots.add(deck.heroIdAt(slot).flatMap(heroRepository::findById));
        }
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderDeck(slots, runtime.callbacks())));
    }

    /**
     * Показывает карточки, доступные для выбранного слота.
     *
     * @param userId  идентификатор игрока
     * @param slot    номер слота
     * @param page    страница
     * @param runtime контекст выполнения
     * @return сообщение с доступными карточками
     */
    public List<Outgoing> cards(long userId, int slot, int page, CommandRuntime runtime) {
        List<InventoryItem> items = deckService.getAvailableCards(userId).stream()
                .map(card -> heroRepository.findById(card.heroId())
                        .map(hero -> new InventoryItem(hero, card.count())))
                .flatMap(Optional::stream)
                .sorted(Comparator
                        .comparing((InventoryItem item) -> item.hero().rarity()).reversed()
                        .thenComparing(item -> item.hero().name()))
                .toList();
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderCardChoice(slot, items, page, runtime.callbacks())));
    }

    /**
     * Формирует сообщение об ошибке.
     *
     * @param runtime контекст выполнения
     * @param text    текст ошибки
     * @return сообщение
     */
    public Outgoing error(CommandRuntime runtime, String text) {
        return new Outgoing(runtime.chatId(), new Message(text));
    }
}
