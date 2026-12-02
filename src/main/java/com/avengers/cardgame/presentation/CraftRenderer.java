package com.avengers.cardgame.presentation;

import com.avengers.cardgame.config.RarityConfig;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.CraftResult;
import com.avengers.cardgame.service.command.CommandNames;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Формирует сообщения крафта карточек.
 */
public class CraftRenderer {

    /** Шаблон заголовка меню крафта. */
    private static final String HEADER_TEMPLATE =
            "🔨 Выбери редкость для крафта. Твой баланс кусочков: %d %s.";

    /** Шаблон надписи на кнопке редкости. */
    private static final String RARITY_BUTTON_TEMPLATE = "%s %s — %d %s";

    /** Количество кнопок редкости в одном ряду. */
    private static final int BUTTONS_PER_ROW = 2;

    /** Рендерер героев. */
    private final HeroRenderer heroRenderer = new HeroRenderer();

    /**
     * Формирует меню выбора редкости для крафта.
     *
     * @param shards        баланс кусочков игрока
     * @param shardsEmoji   эмодзи игровых кусочков
     * @param rarityConfigs экономические параметры редкостей
     * @return сообщение с меню выбора редкости
     */
    public Message renderMenu(int shards, @NotNull String shardsEmoji,
                              @NotNull Map<HeroRarity, RarityConfig> rarityConfigs) {
        String text = HEADER_TEMPLATE.formatted(shards, shardsEmoji);
        List<List<Button>> rows = new ArrayList<>();
        List<Button> currentRow = new ArrayList<>();
        for (HeroRarity rarity : HeroRarity.values()) {
            RarityConfig rarityConfig = rarityConfigs.get(rarity);
            if (rarityConfig == null) {
                throw new IllegalStateException("Missing rarity config for " + rarity);
            }
            currentRow.add(new Button(RARITY_BUTTON_TEMPLATE.formatted(
                    heroRenderer.emoji(rarity), heroRenderer.title(rarity),
                    rarityConfig.craftCost(), shardsEmoji),
                    CommandNames.CRAFT_MAKE + " " + rarity.name()));
            if (currentRow.size() == BUTTONS_PER_ROW) {
                rows.add(currentRow);
                currentRow = new ArrayList<>();
            }
        }
        if (!currentRow.isEmpty()) {
            rows.add(currentRow);
        }
        return new Message(text, rows);
    }

    /**
     * Формирует сообщение об успешном крафте.
     *
     * @param result результат крафта
     * @return сообщение об успешном крафте
     */
    public Message renderCraftSuccess(@NotNull CraftResult result) {
        Hero hero = result.hero();
        String text = """
                🔨 Крафт успешен! Потрачено кусочков: %d.

                %s %s [%s]
                ⚔️ ATK: %d | 🛡 DEF: %d | ❤️ HP: %d

                Остаток кусочков: %d.""".formatted(
                result.shardsSpent(),
                heroRenderer.emoji(hero.rarity()), hero.name(), heroRenderer.title(hero.rarity()),
                hero.attack(), hero.defense(), hero.health(), result.shardsBalance());
        return new Message(text);
    }

    /**
     * Формирует сообщение о нехватке кусочков.
     *
     * @param required требуемое количество кусочков
     * @param available доступное количество кусочков
     * @param missing  недостающее количество кусочков
     * @return сообщение о нехватке кусочков
     */
    public Message renderInsufficientShards(int required, int available, int missing) {
        return new Message("❌ Недостаточно кусочков. Нужно: %d, у тебя: %d. Не хватает: %d."
                .formatted(required, available, missing));
    }
}
