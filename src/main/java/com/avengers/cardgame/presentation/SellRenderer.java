package com.avengers.cardgame.presentation;

import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.CallbackFactory;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.MarketListing;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Формирует сообщения выставления лота на рынок.
 */
public class SellRenderer {

    /** Заголовок выбора карточки. */
    private static final String HEADER_TEMPLATE = "🏷 Выбери карточку для продажи (страница %d/%d):";

    /** Сообщение при отсутствии карточек. */
    private static final String EMPTY_MESSAGE = "У тебя пока нет карточек для продажи.";

    /** Текст кнопки подтверждения. */
    private static final String CONFIRM_BUTTON_TEXT = "Подтвердить";

    /** Текст кнопки отмены. */
    private static final String CANCEL_BUTTON_TEXT = "Отмена";

    /** Рендерер страниц инвентаря. */
    private final InventoryRenderer inventoryRenderer = new InventoryRenderer();

    /** Рендерер героев. */
    private final HeroRenderer heroRenderer = new HeroRenderer();

    /**
     * Формирует сообщение о созданном лоте.
     *
     * @param listing  созданный лот
     * @param hero     герой лота, может быть {@code null}
     * @param currency эмодзи игровой валюты
     * @return сообщение о созданном лоте
     */
    public Message renderCreated(@NotNull MarketListing listing, @Nullable Hero hero, @NotNull String currency) {
        if (hero == null) {
            return new Message("✅ Лот #%d создан за %d %s."
                    .formatted(listing.id(), listing.price(), currency));
        }
        return new Message("✅ Лот #%d создан: %s %s [%s] за %d %s.".formatted(
                listing.id(), heroRenderer.emoji(hero.rarity()), hero.name(),
                heroRenderer.title(hero.rarity()), listing.price(), currency));
    }

    /**
     * Формирует сообщение о некорректном номере страницы.
     *
     * @return сообщение о некорректном номере страницы
     */
    public Message renderInvalidPage() {
        return new Message("Некорректный номер страницы.");
    }

    /**
     * Формирует сообщение о некорректном идентификаторе карточки.
     *
     * @return сообщение о некорректном идентификаторе карточки
     */
    public Message renderInvalidHeroId() {
        return new Message("Некорректный идентификатор карточки.");
    }

    /**
     * Формирует сообщение об отсутствующем герое.
     *
     * @return сообщение об отсутствующем герое
     */
    public Message renderUnknownHero() {
        return new Message("Такой карточки не существует.");
    }

    /**
     * Формирует сообщение об отсутствии карточки в коллекции.
     *
     * @return сообщение об отсутствии карточки в коллекции
     */
    public Message renderCardNotInCollection() {
        return new Message("Этой карточки нет в твоей коллекции.");
    }

    /**
     * Формирует сообщение о некорректных параметрах цены.
     *
     * @return сообщение о некорректных параметрах цены
     */
    public Message renderInvalidPriceArguments() {
        return new Message("Некорректные параметры цены.");
    }

    /**
     * Формирует сообщение о некорректных параметрах лота.
     *
     * @return сообщение о некорректных параметрах лота
     */
    public Message renderInvalidListingArguments() {
        return new Message("Некорректные параметры лота.");
    }

    /**
     * Формирует сообщение о цене вне допустимого диапазона.
     *
     * @param minPrice минимальная допустимая цена
     * @param maxPrice максимальная допустимая цена
     * @param currency эмодзи игровой валюты
     * @return сообщение о недопустимой цене
     */
    public Message renderInvalidPrice(int minPrice, int maxPrice, @NotNull String currency) {
        return new Message("❌ Цена должна быть от %d до %d %s.".formatted(minPrice, maxPrice, currency));
    }

    /**
     * Формирует сообщение об отсутствии карточки для продажи.
     *
     * @return сообщение об отсутствии карточки для продажи
     */
    public Message renderMissingCard() {
        return new Message("❌ У тебя нет этой карточки в коллекции.");
    }

    /**
     * Формирует страницу коллекции для продажи с callback-ами сценария.
     */
    public Message renderSelection(@NotNull List<InventoryItem> items, int page,
                                   @NotNull CallbackFactory callbacks) {
        return inventoryRenderer.render(items, page, EMPTY_MESSAGE, HEADER_TEMPLATE,
                heroId -> callbacks.callback("pick", Long.toString(heroId)),
                pageNumber -> callbacks.callback("page", Integer.toString(pageNumber)));
    }

    /**
     * Формирует сообщение с вариантами цены для сценария.
     */
    public Message renderPrice(@NotNull Hero hero, int minPrice, int maxPrice,
                               @NotNull String currency, @NotNull CallbackFactory callbacks) {
        int averagePrice = (minPrice + maxPrice) / 2;
        String text = """
                %s %s [%s]
                Выбери цену. Допустимо от %d до %d %s.""".formatted(
                heroRenderer.emoji(hero.rarity()), hero.name(), heroRenderer.title(hero.rarity()),
                minPrice, maxPrice, currency);

        List<Button> priceButtons = List.of(
                new Button("Минимум: %d %s".formatted(minPrice, currency),
                        callbacks.callback("price", Long.toString(hero.id()), Integer.toString(minPrice))),
                new Button("Средняя: %d %s".formatted(averagePrice, currency),
                        callbacks.callback("price", Long.toString(hero.id()), Integer.toString(averagePrice))),
                new Button("Максимум: %d %s".formatted(maxPrice, currency),
                        callbacks.callback("price", Long.toString(hero.id()), Integer.toString(maxPrice)))
        );
        return new Message(text, List.of(
                priceButtons,
                List.of(new Button(CANCEL_BUTTON_TEXT, callbacks.callback("cancel")))));
    }

    /**
     * Формирует сообщение с подтверждением выставления лота для сценария.
     */
    public Message renderConfirmation(@NotNull Hero hero, int price, int sellerAmount,
                                      int commissionPercent, @NotNull String currency,
                                      @NotNull CallbackFactory callbacks) {
        String text = """
                🏷 Выставить %s %s [%s] за %d %s?
                Комиссия при продаже: %d%%. Ты получишь %d %s.""".formatted(
                heroRenderer.emoji(hero.rarity()), hero.name(), heroRenderer.title(hero.rarity()),
                price, currency, commissionPercent, sellerAmount, currency);
        return new Message(text, List.of(
                List.of(new Button(CONFIRM_BUTTON_TEXT,
                                callbacks.callback("confirm",
                                        Long.toString(hero.id()), Integer.toString(price))),
                        new Button(CANCEL_BUTTON_TEXT, callbacks.callback("cancel")))));
    }
}
