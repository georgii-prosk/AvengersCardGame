package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

/**
 * Награды игрока за бой.
 *
 * @param gems              начисленная валюта
 * @param ratingDelta       изменение рейтинга
 * @param dailyLimitReached признак того, что суточный лимит наград не позволил начислить валюту
 */
public record BattleRewards(int gems, int ratingDelta, boolean dailyLimitReached) {

    /**
     * Создаёт описание наград с проверкой инвариантов.
     *
     * @throws IllegalArgumentException если количество валюты отрицательное
     */
    public BattleRewards {
        if (gems < 0) {
            throw new IllegalArgumentException("Battle gems must be non-negative");
        }
    }

    /**
     * Возвращает пустые награды.
     *
     * @return награды без валюты и изменения рейтинга
     */
    public static @NotNull BattleRewards none() {
        return new BattleRewards(0, 0, false);
    }
}
