package com.avengers.cardgame.command.commands.sell;

/**
 * События сценария продажи.
 */
public interface SellEvent {

    record Pick(long heroId) implements SellEvent {
    }

    record Page(int page) implements SellEvent {
    }

    record Price(long heroId, int price) implements SellEvent {
    }

    record Confirm(long heroId, int price) implements SellEvent {
    }

    record Cancel() implements SellEvent {
    }
}
