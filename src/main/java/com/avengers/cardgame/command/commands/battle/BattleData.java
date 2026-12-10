package com.avengers.cardgame.command.commands.battle;

import com.avengers.cardgame.service.BotBattlePreview;
import org.jetbrains.annotations.Nullable;

/**
 * Данные сценария боёв.
 *
 * @param opponentsPage текущая страница соперников
 * @param botPreview    выбранный уровень бота и условия боя
 */
public record BattleData(int opponentsPage, @Nullable BotBattlePreview botPreview) {

    /**
     * @return данные для главного меню
     */
    public static BattleData initial() {
        return new BattleData(1, null);
    }

    /**
     * Меняет страницу соперников.
     *
     * @param page номер страницы
     * @return обновлённые данные
     */
    public BattleData withPage(int page) {
        return new BattleData(page, botPreview);
    }

    /**
     * Запоминает выбранного бота.
     *
     * @param preview условия боя с ботом
     * @return обновлённые данные
     */
    public BattleData withBotPreview(BotBattlePreview preview) {
        return new BattleData(opponentsPage, preview);
    }

}
