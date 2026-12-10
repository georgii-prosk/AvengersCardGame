package com.avengers.cardgame.presentation;

import com.avengers.cardgame.fakes.FakeCallbacks;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.DisassembleResult;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Тесты для {@link DisassembleRenderer}.
 */
class DisassembleRendererTest {

    private static final Hero COMMON_HERO =
            new Hero(1L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");
    private static final String SHARDS_EMOJI = "🧩";

    private final DisassembleRenderer renderer = new DisassembleRenderer();
    private final FakeCallbacks callbacks = new FakeCallbacks();

    @Test
    @DisplayName("Показывает страницу карточек для разбора")
    void rendersSelection() {
        Message message = renderer.renderSelection(
                List.of(new InventoryItem(COMMON_HERO, 3)), 1, SHARDS_EMOJI, callbacks);

        Assertions.assertEquals("""
                🧩 Выбери карточку для разбора (страница 1/1):
                ⚪ Pepper — Обычная ×3""", message.text());
        Assertions.assertEquals("pick:1",
                message.buttons().getFirst().getFirst().callbackData());
    }

    @Test
    @DisplayName("Показывает сообщение при отсутствии карточек")
    void rendersEmptySelection() {
        Message message = renderer.renderSelection(List.of(), 1, SHARDS_EMOJI, callbacks);

        Assertions.assertEquals("У тебя пока нет карточек для разбора.", message.text());
        Assertions.assertTrue(message.buttons().isEmpty());
    }

    @Test
    @DisplayName("Показывает варианты количества")
    void rendersQuantity() {
        Message message = renderer.renderQuantity(COMMON_HERO, 7, callbacks);

        Assertions.assertEquals(String.join(System.lineSeparator(),
                "⚪ Pepper [Обычная] ×7",
                "Сколько карточек разобрать?"), message.text());
        Assertions.assertEquals(3, message.buttons().getFirst().size());
        Assertions.assertEquals("qty:1:all",
                message.buttons().getFirst().getLast().callbackData());
    }

    @Test
    @DisplayName("Показывает подтверждение разбора")
    void rendersConfirmation() {
        Message message = renderer.renderConfirmation(
                COMMON_HERO, 7, 5, 25, SHARDS_EMOJI, callbacks);

        Assertions.assertEquals(String.join(System.lineSeparator(),
                "⚪ Pepper [Обычная] ×7",
                "Разобрать карточек: 5?",
                "Получишь кусочков: 25 🧩."), message.text());
        Assertions.assertEquals("confirm:1:5",
                message.buttons().getFirst().getFirst().callbackData());
    }

    @Test
    @DisplayName("Показывает результат разбора")
    void rendersResult() {
        DisassembleResult result = new DisassembleResult(COMMON_HERO, 2, 10, 40);

        Message message = renderer.renderResult(result, SHARDS_EMOJI);

        Assertions.assertEquals("""
                🧩 Разобрано: ⚪ Pepper [Обычная] ×2.
                Получено кусочков: 10.
                Твой баланс кусочков: 40.""", message.text());
    }

    @Test
    @DisplayName("Показывает сообщение о нехватке карточек")
    void rendersNotEnoughCards() {
        Message message = renderer.renderNotEnoughCards("Pepper", 2);

        Assertions.assertEquals(
                "❌ Нельзя разобрать Pepper: свободных копий ×2. "
                        + "Если карточка стоит в колоде, убери её через /deck.",
                message.text());
    }
}
