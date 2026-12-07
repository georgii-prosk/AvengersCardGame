package com.avengers.cardgame.dialog;

import com.avengers.cardgame.command.ActiveCommand;
import org.jetbrains.annotations.Nullable;

/**
 * Активная команда текущего диалога.
 */
public record DialogData(@Nullable ActiveCommand activeCommand) {
}
