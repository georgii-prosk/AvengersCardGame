package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.exception.DeckIncompleteException;
import com.avengers.cardgame.exception.OpponentUnavailableException;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.DeckService;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Загружает карточки колод участников боя.
 */
public class BattleDeckLoader {

    private final DeckService deckService;
    private final HeroRepository heroRepository;

    /**
     * @param deckService    сервис колод
     * @param heroRepository репозиторий героев
     */
    public BattleDeckLoader(@NotNull DeckService deckService,
                            @NotNull HeroRepository heroRepository) {
        this.deckService = Objects.requireNonNull(deckService, "Deck service must not be null");
        this.heroRepository = Objects.requireNonNull(heroRepository,
                "Hero repository must not be null");
    }

    /**
     * Загружает колоду атакующего.
     *
     * @param userId идентификатор атакующего
     * @return карточки в порядке слотов
     * @throws DeckIncompleteException если колода неполная или герой не найден
     */
    public @NotNull List<Hero> attackerDeck(long userId) throws DeckIncompleteException {
        Deck deck = deckService.getDeck(userId);
        List<Hero> cards = new ArrayList<>(Deck.SLOT_COUNT);
        for (int slot = 1; slot <= Deck.SLOT_COUNT; slot++) {
            Long heroId = deck.heroIdAt(slot).orElse(null);
            Hero hero = heroId == null ? null : heroRepository.findById(heroId).orElse(null);
            if (hero == null) {
                throw new DeckIncompleteException(userId);
            }
            cards.add(hero);
        }
        return cards;
    }

    /**
     * Загружает колоду защищающегося.
     *
     * @param opponentId идентификатор защищающегося
     * @return карточки в порядке слотов
     * @throws OpponentUnavailableException если колода неполная или герой не найден
     */
    public @NotNull List<Hero> defenderDeck(long opponentId)
            throws OpponentUnavailableException {
        Deck deck = deckService.getDeck(opponentId);
        List<Hero> cards = new ArrayList<>(Deck.SLOT_COUNT);
        for (int slot = 1; slot <= Deck.SLOT_COUNT; slot++) {
            Long heroId = deck.heroIdAt(slot).orElse(null);
            Hero hero = heroId == null ? null : heroRepository.findById(heroId).orElse(null);
            if (hero == null) {
                throw new OpponentUnavailableException(opponentId);
            }
            cards.add(hero);
        }
        return cards;
    }

    /**
     * Проверяет, что колода игрока заполнена.
     *
     * @param userId идентификатор игрока
     * @throws DeckIncompleteException если колода неполная
     */
    public void ensureComplete(long userId) throws DeckIncompleteException {
        if (!deckService.getDeck(userId).isComplete()) {
            throw new DeckIncompleteException(userId);
        }
    }
}
