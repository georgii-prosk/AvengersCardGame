package com.avengers.cardgame.command.commands.inventory;

/**
 * События сценария просмотра инвентаря.
 */
public interface InventoryEvent {

    record Page(int page) implements InventoryEvent {
    }

    record Card(long heroId) implements InventoryEvent {
    }

    record Back() implements InventoryEvent {
    }
}
