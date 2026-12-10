package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PromoReward;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Тесты для {@link PromoRewardJsonCodec}.
 */
class PromoRewardJsonCodecTest {

    private final PromoRewardJsonCodec codec = new PromoRewardJsonCodec();

    @Test
    @DisplayName("Кодирует и декодирует все виды наград")
    void roundTripsAllRewards() {
        Hero hero = new Hero(10L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");
        List<PromoReward> rewards = List.of(
                new PromoReward.Gems(100),
                new PromoReward.Shards(50),
                new PromoReward.HeroReward(hero),
                new PromoReward.RarityReward(HeroRarity.EPIC)
        );

        String json = codec.encode(rewards);
        List<PromoReward> decoded = codec.decode(json);

        Assertions.assertEquals(rewards, decoded);
    }

    @Test
    @DisplayName("Кодирует и декодирует пустой список")
    void roundTripsEmptyList() {
        String json = codec.encode(List.of());

        Assertions.assertEquals("[]", json);
        Assertions.assertEquals(List.of(), codec.decode(json));
    }

    @Test
    @DisplayName("Отклоняет некорректный JSON")
    void rejectsMalformedJson() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> codec.decode("{"));
    }

    @Test
    @DisplayName("Отклоняет неизвестный тип награды")
    void rejectsUnknownType() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> codec.decode("[{\"type\":\"unknown\"}]"));
    }

    @Test
    @DisplayName("Отклоняет награду без обязательного поля")
    void rejectsMissingAmount() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> codec.decode("[{\"type\":\"gems\"}]"));
    }

    @Test
    @DisplayName("Отклоняет неизвестную редкость")
    void rejectsUnknownRarity() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> codec.decode("[{\"type\":\"rarity\",\"rarity\":\"MYTHIC\"}]"));
    }

    @Test
    @DisplayName("Отклоняет героя без обязательных полей")
    void rejectsIncompleteHero() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> codec.decode("[{\"type\":\"hero\",\"hero\":{\"id\":1}}]"));
    }
}
