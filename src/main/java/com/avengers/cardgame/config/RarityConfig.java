package com.avengers.cardgame.config;

/**
 * Экономические параметры редкости.
 *
 * @param shardsYield количество кусочков, получаемых за разбор одной карточки
 * @param craftCost   количество кусочков, необходимое для крафта одной карточки
 * @param minPrice    минимально допустимая цена лота
 * @param maxPrice    максимально допустимая цена лота
 */
public record RarityConfig(int shardsYield, int craftCost, int minPrice, int maxPrice) {

    /**
     * Проверяет корректность параметров редкости.
     *
     * @throws IllegalArgumentException если количество кусочков или цены неположительные,
     *                                  либо максимальная цена меньше минимальной
     */
    public RarityConfig {
        if (shardsYield <= 0) {
            throw new IllegalArgumentException("Shards yield must be positive");
        }
        if (craftCost <= 0) {
            throw new IllegalArgumentException("Craft cost must be positive");
        }
        if (minPrice <= 0) {
            throw new IllegalArgumentException("Minimum price must be positive");
        }
        if (maxPrice < minPrice) {
            throw new IllegalArgumentException("Maximum price must not be less than minimum price");
        }
    }
}
