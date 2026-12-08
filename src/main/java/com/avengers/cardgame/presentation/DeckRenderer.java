package com.avengers.cardgame.presentation;

import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.CallbackFactory;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.Hero;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Формирует сообщения настройки колоды.
 */
public class DeckRenderer {

    private static final String EMPTY_CARDS_MESSAGE =
            "Нет свободных карточек для колоды. Забери /daily или сними карты с рынка.";
    private static final String BACK_BUTTON_TEXT = "◀️ Назад";

    private final HeroRenderer heroRenderer = new HeroRenderer();
    private final InventoryRenderer inventoryRenderer = new InventoryRenderer();

    /**
     * Формирует сообщение с текущей колодой.
     *
     * @param slots     карточки по слотам
     * @param callbacks фабрика callback-ов
     * @return сообщение с колодой
     */
    public Message renderDeck(@NotNull List<Optional<Hero>> slots,
                              @NotNull CallbackFactory callbacks) {
        StringBuilder text = new StringBuilder("🛡 Твоя колода:");
        List<List<Button>> rows = new ArrayList<>();

        for (int index = 0; index < slots.size(); index++) {
            int slot = index + 1;
            Optional<Hero> hero = slots.get(index);
            text.append("\n\n").append(slot).append(". ");
            if (hero.isEmpty()) {
                text.append("— пусто —");
                rows.add(List.of(new Button(
                        "Слот " + slot + ": пусто",
                        callbacks.callback("slot", Integer.toString(slot)))));
                continue;
            }

            Hero card = hero.get();
            text.append(heroRenderer.emoji(card.rarity()))
                    .append(' ').append(card.name())
                    .append("\n   ⚔️ ").append(card.attack())
                    .append(" | 🛡️ ").append(card.defense())
                    .append(" | ❤️ ").append(card.health());
            rows.add(List.of(
                    new Button("Слот " + slot + ": " + card.name(),
                            callbacks.callback("slot", Integer.toString(slot))),
                    new Button("Очистить",
                            callbacks.callback("clear", Integer.toString(slot)))));
        }

        return new Message(text.toString(), rows);
    }

    /**
     * Формирует выбор карточки для слота колоды.
     *
     * @param slot      номер слота
     * @param items     доступные карточки
     * @param page      запрошенная страница
     * @param callbacks фабрика callback-ов
     * @return сообщение с карточками
     */
    public Message renderCardChoice(int slot, @NotNull List<InventoryItem> items,
                                    int page, @NotNull CallbackFactory callbacks) {
        String header = "🛡 Слот " + slot
                + ": выбери карточку (страница %d/%d):";
        Message pageMessage = inventoryRenderer.render(
                items,
                page,
                EMPTY_CARDS_MESSAGE,
                header,
                heroId -> callbacks.callback("card", Long.toString(heroId)),
                pageNumber -> callbacks.callback("page", Integer.toString(pageNumber))
        );
        List<List<Button>> rows = new ArrayList<>(pageMessage.buttons());
        rows.add(List.of(new Button(BACK_BUTTON_TEXT, callbacks.callback("back"))));
        return new Message(pageMessage.text(), rows);
    }
}
