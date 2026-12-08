package com.avengers.cardgame.presentation;

import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.CallbackFactory;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.service.DisassembleResult;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Формирует сообщения разбора карточек на кусочки.
 */
public class DisassembleRenderer {

    /** Значение аргумента «все карточки». */
    public static final String ALL_ARGUMENT = "all";

    /** Заголовок выбора карточки. */
    private static final String HEADER_TEMPLATE = "Выбери карточку для разбора (страница %d/%d):";

    /** Сообщение при отсутствии карточек. */
    private static final String EMPTY_MESSAGE = "У тебя пока нет карточек для разбора.";

    /** Текст кнопки «Все». */
    private static final String ALL_BUTTON_TEXT = "Все";

    /** Текст кнопки подтверждения. */
    private static final String CONFIRM_BUTTON_TEXT = "Подтвердить";

    /** Текст кнопки отмены. */
    private static final String CANCEL_BUTTON_TEXT = "Отмена";

    /** Максимальное количество копий, предлагаемое кнопкой быстрого выбора. */
    private static final int QUICK_SELECTION_LIMIT = 5;

    /** Разделитель между эмодзи кусочков и заголовком. */
    private static final String TITLE_SEPARATOR = " ";

    /** Рендерер страниц инвентаря. */
    private final InventoryRenderer inventoryRenderer = new InventoryRenderer();

    /** Рендерер героев. */
    private final HeroRenderer heroRenderer = new HeroRenderer();

    /**
     * Формирует сообщение с результатом разбора.
     *
     * @param result      результат разбора
     * @param shardsEmoji эмодзи игровых кусочков
     * @return сообщение с результатом разбора
     */
    public Message renderResult(@NotNull DisassembleResult result, @NotNull String shardsEmoji) {
        Hero hero = result.hero();
        String text = """
                %s Разобрано: %s %s [%s] ×%d.
                Получено кусочков: %d.
                Твой баланс кусочков: %d.""".formatted(
                shardsEmoji,
                heroRenderer.emoji(hero.rarity()), hero.name(), heroRenderer.title(hero.rarity()),
                result.cardsDisassembled(), result.shardsGained(), result.shardsBalance());
        return new Message(text);
    }

    /**
     * Формирует сообщение о нехватке карточек.
     *
     * @param heroName  название карточки
     * @param available доступное количество копий карточки
     * @return сообщение о нехватке карточек
     */
    public Message renderNotEnoughCards(@NotNull String heroName, int available) {
        return new Message(("❌ Нельзя разобрать %s: свободных копий ×%d. "
                + "Если карточка стоит в колоде, убери её через /deck.")
                .formatted(heroName, available));
    }

    /**
     * Формирует страницу коллекции для разбора с callback-ами сценария.
     */
    public Message renderSelection(@NotNull List<InventoryItem> items, int page,
                                   @NotNull String shardsEmoji,
                                   @NotNull CallbackFactory callbacks) {
        String headerTemplate = shardsEmoji + TITLE_SEPARATOR + HEADER_TEMPLATE;
        return inventoryRenderer.render(items, page, EMPTY_MESSAGE, headerTemplate,
                heroId -> callbacks.callback("pick", Long.toString(heroId)),
                pageNumber -> callbacks.callback("page", Integer.toString(pageNumber)));
    }

    /**
     * Формирует сообщение с вариантами количества для сценария.
     */
    public Message renderQuantity(@NotNull Hero hero, int count,
                                  @NotNull CallbackFactory callbacks) {
        String text = "%s %s [%s] ×%d%nСколько карточек разобрать?".formatted(
                heroRenderer.emoji(hero.rarity()), hero.name(), heroRenderer.title(hero.rarity()), count);
        List<List<Button>> rows = new ArrayList<>();
        rows.add(quantityButtons(hero.id(), count, callbacks));
        rows.add(List.of(new Button(CANCEL_BUTTON_TEXT, callbacks.callback("cancel"))));
        return new Message(text, rows);
    }

    /**
     * Формирует сообщение с подтверждением разбора для сценария.
     */
    public Message renderConfirmation(@NotNull Hero hero, int available, int quantity,
                                      int shardsToGain, @NotNull String shardsEmoji,
                                      @NotNull CallbackFactory callbacks) {
        String text = "%s %s [%s] ×%d%nРазобрать карточек: %d?%nПолучишь кусочков: %d %s."
                .formatted(heroRenderer.emoji(hero.rarity()), hero.name(), heroRenderer.title(hero.rarity()),
                        available, quantity, shardsToGain, shardsEmoji);
        return new Message(text, List.of(
                List.of(new Button(CONFIRM_BUTTON_TEXT,
                                callbacks.callback("confirm",
                                        Long.toString(hero.id()), Integer.toString(quantity))),
                        new Button(CANCEL_BUTTON_TEXT, callbacks.callback("cancel")))));
    }

    private List<Button> quantityButtons(long heroId, int count, CallbackFactory callbacks) {
        Set<Integer> values = new LinkedHashSet<>();
        values.add(1);
        values.add(Math.min(QUICK_SELECTION_LIMIT, count));
        List<Button> buttons = new ArrayList<>();
        for (int value : values) {
            buttons.add(new Button(String.valueOf(value),
                    callbacks.callback("qty", Long.toString(heroId), Integer.toString(value))));
        }
        buttons.add(new Button(ALL_BUTTON_TEXT,
                callbacks.callback("qty", Long.toString(heroId), ALL_ARGUMENT)));
        return buttons;
    }
}
