package com.avengers.cardgame.command.commands.disassemble;

/**
 * События сценария разбора карточек.
 */
public interface DisassembleEvent {

    record Pick(long heroId) implements DisassembleEvent {
    }

    record Page(int page) implements DisassembleEvent {
    }

    record Quantity(long heroId, String value) implements DisassembleEvent {
    }

    record Confirm(long heroId, int quantity) implements DisassembleEvent {
    }

    record Cancel() implements DisassembleEvent {
    }
}
