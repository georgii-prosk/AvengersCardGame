package com.avengers.cardgame.command.commands.disassemble;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.DisassembleRenderer;
import com.avengers.cardgame.presentation.InventoryItem;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.service.DisassembleResult;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Формирует сообщения сценария разбора.
 */
public final class DisassemblePresenter {

    private final InventoryLoader inventoryLoader;
    private final DisassembleRenderer renderer = new DisassembleRenderer();
    private final Map<HeroRarity, RarityConfig> rarityConfigs;
    private final String shardsEmoji;

    public DisassemblePresenter(
            InventoryLoader inventoryLoader,
            Map<HeroRarity, RarityConfig> rarityConfigs,
            String shardsEmoji
    ) {
        this.inventoryLoader = inventoryLoader;
        this.rarityConfigs = rarityConfigs;
        this.shardsEmoji = shardsEmoji;
    }

    public List<Outgoing> selection(DisassembleData data, CommandRuntime runtime) {
        List<InventoryItem> items = inventoryLoader.loadAndSortItems(runtime.userId());
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderSelection(items, data.page(), shardsEmoji, runtime.callbacks())));
    }

    public List<Outgoing> quantity(Hero hero, int available, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderQuantity(hero, available, runtime.callbacks())));
    }

    public List<Outgoing> confirmation(DisassembleData data, Hero hero, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderConfirmation(
                        hero,
                        data.available(),
                        data.quantity(),
                        data.quantity() * shardsYield(hero.rarity()),
                        shardsEmoji,
                        runtime.callbacks())));
    }

    public List<Outgoing> result(DisassembleResult result, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderResult(result, shardsEmoji)));
    }

    public List<Outgoing> notEnoughCards(String heroName, int available, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderNotEnoughCards(heroName, available)));
    }

    public List<Outgoing> cardNotInCollection(CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                new Message("Этой карточки нет в твоей коллекции.")));
    }

    public List<Outgoing> invalidQuantity(CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                new Message("Некорректное количество карточек.")));
    }

    public Optional<InventoryItem> item(long userId, Long heroId) {
        if (heroId == null) {
            return Optional.empty();
        }
        return inventoryLoader.findItem(userId, heroId);
    }

    public Optional<Hero> hero(long userId, Long heroId) {
        return item(userId, heroId).map(InventoryItem::hero);
    }

    public int shardsYield(HeroRarity rarity) {
        RarityConfig config = rarityConfigs.get(rarity);
        if (config == null) {
            throw new IllegalStateException("Missing rarity config for " + rarity);
        }
        return config.shardsYield();
    }
}
