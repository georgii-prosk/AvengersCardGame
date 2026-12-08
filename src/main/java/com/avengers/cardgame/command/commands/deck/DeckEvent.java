package com.avengers.cardgame.command.commands.deck;

/**
 * События сценария настройки колоды.
 */
public interface DeckEvent {

    record SelectSlot(int slot) implements DeckEvent {
    }

    record ClearSlot(int slot) implements DeckEvent {
    }

    record PickCard(long heroId) implements DeckEvent {
    }

    record Page(int page) implements DeckEvent {
    }

    record Back() implements DeckEvent {
    }
}
