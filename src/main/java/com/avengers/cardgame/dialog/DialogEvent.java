package com.avengers.cardgame.dialog;

import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.UserInput;

import java.util.List;

/**
 * События корневого автомата.
 */
public sealed interface DialogEvent {

    record CommandEntered(Command command, List<String> args) implements DialogEvent {
        public CommandEntered {
            args = List.copyOf(args);
        }
    }

    record DataEntered(UserInput input) implements DialogEvent {
    }
}
