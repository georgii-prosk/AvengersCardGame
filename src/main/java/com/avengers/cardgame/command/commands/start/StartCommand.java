package com.avengers.cardgame.command.commands.start;

import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;

import java.util.List;
import java.util.Optional;

/**
 * Команда /start.
 */
public final class StartCommand implements Command {

    private final CommandName name = new CommandName("/start");

    @Override
    public CommandName name() {
        return name;
    }

    @Override
    public String description() {
        return "запуск бота.";
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) {
        String greeting = """
                Привет! Это бот AvengersCardGame.
                Тут ты можешь собирать свою коллекцию карточек мстителей,
                обмениваться карточками с другими игроками и устраивать сражения.
                """;
        return new CommandStart(Optional.empty(),
                List.of(new Outgoing(ctx.chatId(), new Message(greeting))));
    }
}
