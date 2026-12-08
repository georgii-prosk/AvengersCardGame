package com.avengers.cardgame.command.commands.help;

import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Команда /help.
 */
public final class HelpCommand implements Command {

    private final CommandName name = new CommandName("/help");
    private final Supplier<List<Command>> commands;

    public HelpCommand(Supplier<List<Command>> commands) {
        this.commands = commands;
    }

    @Override
    public CommandName name() {
        return name;
    }

    @Override
    public String description() {
        return "помощь.";
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) {
        List<String> lines = commands.get().stream()
                .sorted(Comparator.comparing(command -> command.name().value()))
                .map(command -> "%s - %s".formatted(command.name().value(), command.description()))
                .toList();
        String text = String.join("\n", lines) + "\n";
        return new CommandStart(Optional.empty(),
                List.of(new Outgoing(ctx.chatId(), new Message(text))));
    }
}
