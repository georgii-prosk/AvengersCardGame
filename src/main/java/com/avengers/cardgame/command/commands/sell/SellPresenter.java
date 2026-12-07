package com.avengers.cardgame.command.commands.sell;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.presentation.InventoryItem;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.presentation.SellRenderer;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Формирует сообщения сценария продажи.
 */
public final class SellPresenter {

    private final InventoryLoader inventoryLoader;
    private final SellRenderer renderer = new SellRenderer();
    private final Map<HeroRarity, RarityConfig> rarityConfigs;
    private final String currencyEmoji;
    private final int commissionPercent;

    public SellPresenter(
            InventoryLoader inventoryLoader,
            Map<HeroRarity, RarityConfig> rarityConfigs,
            String currencyEmoji,
            int commissionPercent
    ) {
        this.inventoryLoader = inventoryLoader;
        this.rarityConfigs = rarityConfigs;
        this.currencyEmoji = currencyEmoji;
        this.commissionPercent = commissionPercent;
    }

    public List<Outgoing> selection(SellData data, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(), selectionMessage(data, runtime)));
    }

    public List<Outgoing> price(SellData data, Hero hero, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderPrice(hero, data.minPrice(), data.maxPrice(),
                        currencyEmoji, runtime.callbacks())));
    }

    public List<Outgoing> confirmation(SellData data, Hero hero, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderConfirmation(hero, data.price(), sellerAmount(data.price()),
                        commissionPercent, currencyEmoji, runtime.callbacks())));
    }

    public List<Outgoing> created(MarketListing listing, Hero hero, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderCreated(listing, hero, currencyEmoji)));
    }

    public List<Outgoing> missingCard(CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(), renderer.renderMissingCard()));
    }

    public List<Outgoing> invalidPrice(int min, int max, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                renderer.renderInvalidPrice(min, max, currencyEmoji)));
    }

    public int sellerAmount(int price) {
        return price - price * commissionPercent / 100;
    }

    public RarityConfig rarityConfig(HeroRarity rarity) {
        RarityConfig config = rarityConfigs.get(rarity);
        if (config == null) {
            throw new IllegalStateException("Missing rarity config for " + rarity);
        }
        return config;
    }

    public Optional<Hero> hero(long userId, Long heroId) {
        if (heroId == null) {
            return Optional.empty();
        }
        return inventoryLoader.findItem(userId, heroId).map(InventoryItem::hero);
    }

    private Message selectionMessage(SellData data, CommandRuntime runtime) {
        List<InventoryItem> items = inventoryLoader.loadAndSortItems(runtime.userId());
        return renderer.renderSelection(items, data.page(), runtime.callbacks());
    }
}
