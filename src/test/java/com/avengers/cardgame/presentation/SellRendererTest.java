package com.avengers.cardgame.presentation;

import com.avengers.cardgame.fakes.FakeCallbacks;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.MarketListing;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Тесты для {@link SellRenderer}.
 */
class SellRendererTest {

    private static final Hero COMMON_HERO =
            new Hero(1L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");
    private static final String CURRENCY = "💎";

    private final SellRenderer renderer = new SellRenderer();
    private final FakeCallbacks callbacks = new FakeCallbacks();

    @Test
    @DisplayName("Показывает страницу карточек для продажи")
    void rendersSelection() {
        Message message = renderer.renderSelection(
                List.of(new InventoryItem(COMMON_HERO, 2)), 1, callbacks);

        Assertions.assertEquals("""
                🏷 Выбери карточку для продажи (страница 1/1):
                ⚪ Pepper — Обычная ×2""", message.text());
        Assertions.assertEquals("pick:1",
                message.buttons().getFirst().getFirst().callbackData());
    }

    @Test
    @DisplayName("Показывает сообщение при отсутствии карточек")
    void rendersEmptySelection() {
        Message message = renderer.renderSelection(List.of(), 1, callbacks);

        Assertions.assertEquals("У тебя пока нет карточек для продажи.", message.text());
        Assertions.assertTrue(message.buttons().isEmpty());
    }

    @Test
    @DisplayName("Показывает варианты цены")
    void rendersPrice() {
        Message message = renderer.renderPrice(COMMON_HERO, 10, 100, CURRENCY, callbacks);

        Assertions.assertEquals("""
                ⚪ Pepper [Обычная]
                Выбери цену. Допустимо от 10 до 100 💎.""", message.text());
        Assertions.assertEquals(3, message.buttons().getFirst().size());
        Assertions.assertEquals("price:1:10",
                message.buttons().getFirst().getFirst().callbackData());
        Assertions.assertEquals("price:1:55",
                message.buttons().getFirst().get(1).callbackData());
        Assertions.assertEquals("price:1:100",
                message.buttons().getFirst().getLast().callbackData());
    }

    @Test
    @DisplayName("Показывает подтверждение выставления лота")
    void rendersConfirmation() {
        Message message = renderer.renderConfirmation(
                COMMON_HERO, 100, 95, 5, CURRENCY, callbacks);

        Assertions.assertEquals("""
                🏷 Выставить ⚪ Pepper [Обычная] за 100 💎?
                Комиссия при продаже: 5%. Ты получишь 95 💎.""", message.text());
        Assertions.assertEquals("confirm:1:100",
                message.buttons().getFirst().getFirst().callbackData());
    }

    @Test
    @DisplayName("Показывает сообщение о созданном лоте")
    void rendersCreated() {
        MarketListing listing = new MarketListing(7L, 2L, 1L, 100, LocalDateTime.now());

        Message message = renderer.renderCreated(listing, COMMON_HERO, CURRENCY);

        Assertions.assertEquals("✅ Лот #7 создан: ⚪ Pepper [Обычная] за 100 💎.",
                message.text());
    }

    @Test
    @DisplayName("Показывает сообщение о созданном лоте без героя")
    void rendersCreatedWithoutHero() {
        MarketListing listing = new MarketListing(7L, 2L, 1L, 100, LocalDateTime.now());

        Message message = renderer.renderCreated(listing, null, CURRENCY);

        Assertions.assertEquals("✅ Лот #7 создан за 100 💎.", message.text());
    }

    @Test
    @DisplayName("Показывает сообщения об ошибках выставления лота")
    void rendersErrorMessages() {
        Assertions.assertEquals("❌ Цена должна быть от 10 до 100 💎.",
                renderer.renderInvalidPrice(10, 100, CURRENCY).text());
        Assertions.assertEquals(
                "❌ Нет свободной копии этой карточки. "
                        + "Возможно, она стоит в колоде или уже выставлена на рынок.",
                renderer.renderMissingCard().text());
    }
}
