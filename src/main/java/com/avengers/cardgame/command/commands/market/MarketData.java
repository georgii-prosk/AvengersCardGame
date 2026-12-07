package com.avengers.cardgame.command.commands.market;

/**
 * Данные сценария рынка.
 *
 * @param page      текущая страница
 * @param filter    текущий фильтр редкости
 * @param listingId выбранный лот
 */
public record MarketData(int page, String filter, Long listingId) {

    public MarketData withPage(int newPage) {
        return new MarketData(newPage, filter, listingId);
    }

    public MarketData withFilter(String newFilter) {
        return new MarketData(1, newFilter, listingId);
    }

    public MarketData withListing(Long newListingId) {
        return new MarketData(page, filter, newListingId);
    }
}
