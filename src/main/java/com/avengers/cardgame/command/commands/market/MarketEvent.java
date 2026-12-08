package com.avengers.cardgame.command.commands.market;

/**
 * События сценария рынка.
 */
public interface MarketEvent {

    record Page(String filter, int page) implements MarketEvent {
    }

    record Filter(String filter) implements MarketEvent {
    }

    record Mine() implements MarketEvent {
    }

    record Back() implements MarketEvent {
    }

    record Buy(long listingId) implements MarketEvent {
    }

    record Confirm(long listingId) implements MarketEvent {
    }

    record CancelListing(long listingId) implements MarketEvent {
    }

    record Cancel() implements MarketEvent {
    }
}
