package com.avengers.cardgame.command.commands.craft;

import com.avengers.cardgame.model.HeroRarity;

/**
 * События сценария крафта.
 */
public interface CraftEvent {

    record Rarity(HeroRarity rarity) implements CraftEvent {
    }

    record Confirm(HeroRarity rarity) implements CraftEvent {
    }

    record Cancel() implements CraftEvent {
    }
}
