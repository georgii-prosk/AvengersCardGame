package com.avengers.cardgame.presentation;

import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.CallbackFactory;
import com.avengers.cardgame.messaging.Message;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * Формирует текстовое представление инвентаря пользователя с пагинацией.
 */
public class InventoryRenderer {
    /** Сообщение, отображаемое при отсутствии карточек. */
    private static final String EMPTY_MESSAGE = "У тебя пока нет карточек. Забери ежедневную награду командой /daily!";

    /** Шаблон заголовка страницы (текущая страница / всего страниц). */
    private static final String HEADER_TEMPLATE = "Твоя коллекция (страница %d/%d):";

    /** Шаблон строки карточки в тексте (эмодзи, имя, редкость, количество). */
    private static final String LINE_TEMPLATE = "%s %s — %s ×%d";

    /** Шаблон надписи на кнопке карточки (эмодзи, имя, количество). */
    private static final String CARD_BUTTON_TEMPLATE = "%s %s ×%d";

    /** Надпись кнопки перехода на предыдущую страницу. */
    private static final String PREVIOUS_BUTTON_TEXT = "◀️ Назад";

    /** Надпись кнопки перехода на следующую страницу. */
    private static final String NEXT_BUTTON_TEXT = "Вперёд ▶️";

    /** Количество карточек, отображаемых на одной странице. */
    private static final int PAGE_SIZE = 5;

    /** Рендерер для карточек героев. */
    private final HeroRenderer heroRenderer = new HeroRenderer();

    /**
     * Формирует страницу с callback-ами, построенными внешним сценарием.
     *
     * @param items             отсортированный список записей
     * @param page              запрошенная страница
     * @param emptyMessage      сообщение при отсутствии карточек
     * @param headerTemplate    шаблон заголовка
     * @param cardCallback      callback для карточки по её идентификатору
     * @param pageCallback      callback для страницы по её номеру
     * @return сообщение с текстом и кнопками
     */
    public Message render(List<InventoryItem> items, int page,
                          String emptyMessage, String headerTemplate,
                          Function<Long, String> cardCallback,
                          IntFunction<String> pageCallback) {
        if (items.isEmpty()) {
            return new Message(emptyMessage);
        }

        int totalPages = (items.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int currentPage = Math.clamp(page, 1, totalPages);
        int from = (currentPage - 1) * PAGE_SIZE;
        List<InventoryItem> pageItems = items.subList(from, Math.min(from + PAGE_SIZE, items.size()));

        StringBuilder text = new StringBuilder(headerTemplate.formatted(currentPage, totalPages));
        List<List<Button>> rows = new ArrayList<>();

        for (InventoryItem item : pageItems) {
            var hero = item.hero();
            var rarity = hero.rarity();
            text.append('\n').append(LINE_TEMPLATE.formatted(
                    heroRenderer.emoji(rarity), hero.name(), heroRenderer.title(rarity), item.count()));
            rows.add(List.of(new Button(CARD_BUTTON_TEMPLATE.formatted(
                    heroRenderer.emoji(rarity), hero.name(), item.count()),
                    cardCallback.apply(hero.id()))));
        }

        List<Button> navigation = new ArrayList<>();
        if (currentPage > 1) {
            navigation.add(new Button(PREVIOUS_BUTTON_TEXT, pageCallback.apply(currentPage - 1)));
        }
        if (currentPage < totalPages) {
            navigation.add(new Button(NEXT_BUTTON_TEXT, pageCallback.apply(currentPage + 1)));
        }
        if (!navigation.isEmpty()) {
            rows.add(navigation);
        }

        return new Message(text.toString(), rows);
    }

    /**
     * Формирует страницу инвентаря с callback-ами сценария.
     *
     * @param items     отсортированный список записей
     * @param page      запрошенная страница
     * @param callbacks фабрика callback-ов
     * @return сообщение с текстом и кнопками
     */
    public Message renderFlow(List<InventoryItem> items, int page, CallbackFactory callbacks) {
        return render(items, page, EMPTY_MESSAGE, HEADER_TEMPLATE,
                heroId -> callbacks.callback("card", Long.toString(heroId)),
                pageNumber -> callbacks.callback("page", Integer.toString(pageNumber)));
    }
}