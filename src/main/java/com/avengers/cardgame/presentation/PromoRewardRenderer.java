package com.avengers.cardgame.presentation;

import com.avengers.cardgame.model.PromoReward;

import java.util.Objects;

/**
 * Формирует текстовое представление награды промокода.
 */
public class PromoRewardRenderer {

    /** Эмодзи валюты. */
    private final String currencyEmoji;

    /** Эмодзи кусочков. */
    private final String shardsEmoji;

    /** Рендерер героев. */
    private final HeroRenderer heroRenderer = new HeroRenderer();

    /**
     * @param currencyEmoji эмодзи валюты
     * @param shardsEmoji   эмодзи кусочков
     */
    public PromoRewardRenderer(String currencyEmoji, String shardsEmoji) {
        this.currencyEmoji = Objects.requireNonNull(currencyEmoji,
                "Currency emoji must not be null");
        this.shardsEmoji = Objects.requireNonNull(shardsEmoji,
                "Shards emoji must not be null");
    }

    /**
     * Формирует строку награды.
     *
     * @param reward награда
     * @return описание награды
     */
    public String render(PromoReward reward) {
        return switch (reward) {
            case PromoReward.Gems gems -> currencyEmoji + " +" + gems.amount();
            case PromoReward.Shards shards -> shardsEmoji + " +" + shards.amount();
            case PromoReward.HeroReward heroReward -> "🦸 "
                    + heroRenderer.emoji(heroReward.hero().rarity()) + " "
                    + heroReward.hero().name() + " ["
                    + heroRenderer.title(heroReward.hero().rarity()) + "]";
            case PromoReward.RarityReward rarityReward -> "🎲 "
                    + heroRenderer.title(rarityReward.rarity());
        };
    }
}
