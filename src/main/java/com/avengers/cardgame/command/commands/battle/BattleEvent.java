package com.avengers.cardgame.command.commands.battle;

/**
 * События сценария боёв.
 */
public interface BattleEvent {

    record RandomBattle() implements BattleEvent {
    }

    record Opponents() implements BattleEvent {
    }

    record OpponentsPage(int page) implements BattleEvent {
    }

    record Opponent(long userId) implements BattleEvent {
    }

    record BotLevels() implements BattleEvent {
    }

    record BotLevel(int level) implements BattleEvent {
    }

    record ConfirmBot() implements BattleEvent {
    }

    record Back() implements BattleEvent {
    }
}
