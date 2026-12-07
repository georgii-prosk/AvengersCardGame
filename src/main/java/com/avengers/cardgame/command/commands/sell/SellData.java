package com.avengers.cardgame.command.commands.sell;

/**
 * Данные сценария продажи.
 *
 * @param page     текущая страница коллекции
 * @param heroId   выбранная карточка
 * @param price    выбранная цена
 * @param minPrice минимальная допустимая цена
 * @param maxPrice максимальная допустимая цена
 */
public record SellData(
        int page,
        Long heroId,
        Integer price,
        int minPrice,
        int maxPrice
) {

    public SellData withPage(int newPage) {
        return new SellData(newPage, heroId, price, minPrice, maxPrice);
    }

    public SellData withHero(long newHeroId, int newMinPrice, int newMaxPrice) {
        return new SellData(page, newHeroId, price, newMinPrice, newMaxPrice);
    }

    public SellData withPrice(int newPrice) {
        return new SellData(page, heroId, newPrice, minPrice, maxPrice);
    }
}
