package com.avengers.cardgame.command.commands.craft;

import com.avengers.cardgame.model.HeroRarity;

/**
 * Данные сценария крафта.
 *
 * @param rarity выбранная редкость
 */
public record CraftData(HeroRarity rarity) {
}
