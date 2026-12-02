package com.avengers.cardgame.command;

import com.avengers.cardgame.presentation.DisassembleRenderer;
import com.avengers.cardgame.presentation.InventoryItem;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;

import java.util.List;

/**
 * Обработчик команды /disassemble_page (переключение страницы коллекции для разбора).
 */
public class DisassemblePageCommandHandler implements CommandHandler {

    /** Загрузчик коллекции карточек. */
    private final InventoryLoader inventoryLoader;

    /** Эмодзи игровых кусочков. */
    private final String shardsEmoji;

    /** Рендерер разбора карточек. */
    private final DisassembleRenderer disassembleRenderer = new DisassembleRenderer();

    /**
     * @param userCardRepository репозиторий карточек пользователей
     * @param heroRepository     репозиторий героев
     * @param shardsEmoji        эмодзи игровых кусочков
     */
    public DisassemblePageCommandHandler(UserCardRepository userCardRepository, HeroRepository heroRepository,
                                         String shardsEmoji) {
        this.inventoryLoader = new InventoryLoader(userCardRepository, heroRepository);
        this.shardsEmoji = shardsEmoji;
    }

    @Override
    public void handle(CommandContext context) {
        if (context.arguments().size() != 1) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidPage(), context.chatId());
            return;
        }
        int page;
        try {
            page = Integer.parseInt(context.arguments().getFirst());
        } catch (NumberFormatException exception) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidPage(), context.chatId());
            return;
        }
        List<InventoryItem> items = inventoryLoader.loadAndSortItems(context.userId());
        context.bot().sendMessage(
                disassembleRenderer.renderSelection(items, page, shardsEmoji),
                context.chatId());
    }
}
