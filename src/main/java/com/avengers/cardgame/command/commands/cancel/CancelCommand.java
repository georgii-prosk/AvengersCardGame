package com.avengers.cardgame.command.commands.cancel;

import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandStart;

import java.util.List;
import java.util.Optional;

/**
 * Команда /cancel. Отмена активного сценария выполняется корневым автоматом
 * до запуска этой команды, поэтому здесь достаточно пустого результата.
 */
public final class CancelCommand implements Command {

    private final CommandName name = new CommandName("/cancel");

    @Override
    public CommandName name() {
        return name;
    }

    @Override
    public String description() {
        return "отменить текущее действие.";
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) {
        return new CommandStart(Optional.empty(), List.of());
    }
}
