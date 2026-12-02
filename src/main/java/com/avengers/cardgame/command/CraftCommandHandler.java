package com.avengers.cardgame.command;

import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.presentation.CraftRenderer;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;
import com.avengers.cardgame.service.UserService;

import java.util.Map;

/**
 * Обработчик команды /craft (меню выбора редкости).
 */
public class CraftCommandHandler implements CommandHandler {

    /** Сервис пользователей. */
    private final UserService userService;

    /** Эмодзи игровых кусочков. */
    private final String shardsEmoji;

    /** Экономические параметры редкостей. */
    private final Map<HeroRarity, RarityConfig> rarityConfigs;

    /** Рендерер крафта. */
    private final CraftRenderer craftRenderer = new CraftRenderer();

    /**
     * @param userService   сервис пользователей
     * @param shardsEmoji   эмодзи игровых кусочков
     * @param rarityConfigs экономические параметры редкостей
     */
    public CraftCommandHandler(UserService userService, String shardsEmoji,
                               Map<HeroRarity, RarityConfig> rarityConfigs) {
        this.userService = userService;
        this.shardsEmoji = shardsEmoji;
        this.rarityConfigs = rarityConfigs;
    }

    @Override
    public void handle(CommandContext context) throws AppException {
        User user = userService.getByUserId(context.userId());
        context.bot().sendMessage(
                craftRenderer.renderMenu(user.shards(), shardsEmoji, rarityConfigs), context.chatId());
    }
}
