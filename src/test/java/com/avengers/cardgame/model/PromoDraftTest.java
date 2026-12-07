package com.avengers.cardgame.model;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

/**
 * Тесты для {@link PromoDraft}.
 */
class PromoDraftTest {

    private static final String CODE = "PROMO_2026";

    @Test
    @DisplayName("Не допускает пустой код")
    void rejectsBlankCode() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new PromoDraft.NameSelection(1L, " "));
    }

    @Test
    @DisplayName("Не допускает отрицательный лимит")
    void rejectsNegativeLimit() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new PromoDraft.LimitSelection(1L, CODE, -1));
    }

    @Test
    @DisplayName("Добавляет награду после возврата с шага наград")
    void appendRewardAfterBack() {
        PromoDraft.ExpirationSelection expiration = new PromoDraft.ExpirationSelection(
                1L, CODE, 0, null, List.of(new PromoReward.Gems(10)));

        PromoDraft.RewardsSelection rewards =
                expiration.reward(new PromoReward.Shards(5));

        Assertions.assertEquals(
                List.of(new PromoReward.Gems(10), new PromoReward.Shards(5)),
                rewards.rewards().toList());
    }

    @Test
    @DisplayName("Создаёт промокод из подтверждения")
    void buildsPromoCodeFromConfirmation() {
        LocalDate expiresOn = LocalDate.of(2030, 1, 1);
        PromoDraft.Confirmation confirmation = new PromoDraft.Confirmation(
                1L, CODE, 5, expiresOn,
                NonEmptyList.of(new PromoReward.Gems(10)));

        PromoCode promoCode = confirmation.build();

        Assertions.assertEquals(0L, promoCode.id());
        Assertions.assertEquals(CODE, promoCode.code());
        Assertions.assertEquals(5, promoCode.activationLimit());
        Assertions.assertEquals(expiresOn, promoCode.expiresOn());
        Assertions.assertTrue(promoCode.active());
        Assertions.assertEquals(1, promoCode.rewards().size());
        Assertions.assertEquals(0, promoCode.activationCount());
    }
}
