package com.avengers.cardgame.command.commands.inventory;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.presentation.HeroRenderer;
import com.avengers.cardgame.presentation.InventoryItem;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.presentation.InventoryRenderer;

import java.util.List;
import java.util.Optional;

/**
 * Формирует сообщения сценария просмотра инвентаря.
 */
public final class InventoryPresenter {

    private final InventoryLoader inventoryLoader;
    private final InventoryRenderer inventoryRenderer = new InventoryRenderer();
    private final HeroRenderer heroRenderer = new HeroRenderer();

    public InventoryPresenter(InventoryLoader inventoryLoader) {
        this.inventoryLoader = inventoryLoader;
    }

    public List<Outgoing> page(InventoryData data, CommandRuntime runtime) {
        List<InventoryItem> items = inventoryLoader.loadAndSortItems(runtime.userId());
        return List.of(new Outgoing(runtime.chatId(),
                inventoryRenderer.renderFlow(items, data.page(), runtime.callbacks())));
    }

    public List<Outgoing> card(InventoryItem item, CommandRuntime runtime) {
        Message card = new Message(
                heroRenderer.render(item.hero(), item.count()),
                List.of(List.of(new Button("◀️ Назад",
                        runtime.callbacks().callback("back")))));
        return List.of(new Outgoing(runtime.chatId(), card));
    }

    public List<Outgoing> cardNotInCollection(CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                new Message("Этой карточки нет в твоей коллекции.")));
    }

    public Optional<InventoryItem> item(long userId, long heroId) {
        return inventoryLoader.findItem(userId, heroId);
    }
}
