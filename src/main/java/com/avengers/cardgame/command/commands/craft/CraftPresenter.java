package com.avengers.cardgame.command.commands.craft;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InsufficientShardsException;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.presentation.CraftRenderer;
import com.avengers.cardgame.presentation.HeroRenderer;
import com.avengers.cardgame.service.CraftResult;
import com.avengers.cardgame.service.UserService;

import java.util.List;
import java.util.Map;

/**
 * Формирует сообщения сценария крафта.
 */
public final class CraftPresenter {

    private final UserService userService;
    private final Map<HeroRarity, RarityConfig> rarityConfigs;
    private final String shardsEmoji;
    private final CraftRenderer craftRenderer = new CraftRenderer();
    private final HeroRenderer heroRenderer = new HeroRenderer();

    public CraftPresenter(
            UserService userService,
            Map<HeroRarity, RarityConfig> rarityConfigs,
            String shardsEmoji
    ) {
        this.userService = userService;
        this.rarityConfigs = rarityConfigs;
        this.shardsEmoji = shardsEmoji;
    }

    public Message menu(CommandRuntime runtime) throws AppException {
        User user = userService.getByUserId(runtime.userId());
        return craftRenderer.renderMenu(user.shards(), shardsEmoji, rarityConfigs,
                runtime.callbacks());
    }

    public Message menuOrError(CommandRuntime runtime) {
        try {
            return menu(runtime);
        } catch (AppException exception) {
            return new Message("Произошла ошибка при обработке команды.");
        }
    }

    public Message confirmation(HeroRarity rarity, RarityConfig config, CommandRuntime runtime) {
        String text = "🔨 Скрафтить %s %s за %d %s?"
                .formatted(heroRenderer.emoji(rarity), heroRenderer.title(rarity),
                        config.craftCost(), shardsEmoji);
        return new Message(text, List.of(
                List.of(new Button("Подтвердить", runtime.callbacks().callback("confirm")),
                        new Button("Отмена", runtime.callbacks().callback("cancel")))));
    }

    public List<Outgoing> success(CraftResult result, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(),
                craftRenderer.renderCraftSuccess(result)));
    }

    public List<Outgoing> insufficientShards(
            InsufficientShardsException exception, CommandRuntime runtime
    ) {
        return List.of(new Outgoing(runtime.chatId(),
                craftRenderer.renderInsufficientShards(
                        exception.required(), exception.available(), exception.missing())));
    }

    public RarityConfig rarityConfig(HeroRarity rarity) {
        RarityConfig config = rarityConfigs.get(rarity);
        if (config == null) {
            throw new IllegalStateException("Missing rarity config for " + rarity);
        }
        return config;
    }
}
