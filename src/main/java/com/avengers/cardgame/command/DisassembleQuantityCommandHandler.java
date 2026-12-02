package com.avengers.cardgame.command;

import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.DisassembleRenderer;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Обработчик команды /disassemble_qty (подтверждение выбранного количества карточек).
 */
public class DisassembleQuantityCommandHandler implements CommandHandler {

    /** Репозиторий героев. */
    private final HeroRepository heroRepository;

    /** Эмодзи игровых кусочков. */
    private final String shardsEmoji;

    /** Экономические параметры редкостей. */
    private final Map<HeroRarity, RarityConfig> rarityConfigs;

    /** Загрузчик коллекции карточек. */
    private final InventoryLoader inventoryLoader;

    /** Рендерер разбора карточек. */
    private final DisassembleRenderer disassembleRenderer = new DisassembleRenderer();

    /**
     * @param userCardRepository репозиторий карточек пользователей
     * @param heroRepository     репозиторий героев
     * @param shardsEmoji        эмодзи игровых кусочков
     * @param rarityConfigs      экономические параметры редкостей
     */
    public DisassembleQuantityCommandHandler(UserCardRepository userCardRepository, HeroRepository heroRepository,
                                             String shardsEmoji,
                                             Map<HeroRarity, RarityConfig> rarityConfigs) {
        this.heroRepository = heroRepository;
        this.shardsEmoji = shardsEmoji;
        this.rarityConfigs = rarityConfigs;
        this.inventoryLoader = new InventoryLoader(userCardRepository, heroRepository);
    }

    @Override
    public void handle(CommandContext context) {
        List<String> arguments = context.arguments();
        if (arguments.size() != 2) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidQuantity(), context.chatId());
            return;
        }
        long heroId;
        try {
            heroId = Long.parseLong(arguments.get(0));
        } catch (NumberFormatException exception) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidHeroId(), context.chatId());
            return;
        }
        Hero hero = heroRepository.findById(heroId).orElse(null);
        if (hero == null) {
            context.bot().sendMessage(disassembleRenderer.renderUnknownHero(), context.chatId());
            return;
        }
        int available = inventoryLoader.countCards(context.userId(), heroId);
        if (available <= 0) {
            context.bot().sendMessage(disassembleRenderer.renderCardNotInCollection(), context.chatId());
            return;
        }
        Optional<Integer> parsedQuantity = parseQuantity(arguments.get(1), available);
        if (parsedQuantity.isEmpty()) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidQuantity(), context.chatId());
            return;
        }
        int quantity = parsedQuantity.get();
        if (quantity <= 0) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidQuantity(), context.chatId());
            return;
        }
        if (quantity > available) {
            context.bot().sendMessage(
                    disassembleRenderer.renderNotEnoughCards(hero.name(), available), context.chatId());
            return;
        }

        RarityConfig rarityConfig = rarityConfigs.get(hero.rarity());
        if (rarityConfig == null) {
            throw new IllegalStateException("Missing rarity config for " + hero.rarity());
        }
        int shardsToGain = quantity * rarityConfig.shardsYield();
        context.bot().sendMessage(disassembleRenderer.renderConfirmation(
                hero, available, quantity, shardsToGain, shardsEmoji), context.chatId());
    }

    /**
     * Преобразует аргумент количества в число.
     *
     * @param token     аргумент пользователя
     * @param available доступное количество карточек
     * @return количество карточек, если разбор удался
     */
    private Optional<Integer> parseQuantity(String token, int available) {
        if (DisassembleRenderer.ALL_ARGUMENT.equalsIgnoreCase(token)) {
            return Optional.of(available);
        }
        try {
            return Optional.of(Integer.parseInt(token));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
