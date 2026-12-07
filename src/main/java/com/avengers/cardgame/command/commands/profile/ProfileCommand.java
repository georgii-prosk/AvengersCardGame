package com.avengers.cardgame.command.commands.profile;

import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.service.UserService;

import java.util.List;
import java.util.Optional;

/**
 * Команда /profile.
 */
public final class ProfileCommand implements Command {

    private final CommandName name = new CommandName("/profile");
    private final UserService userService;

    public ProfileCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    public CommandName name() {
        return name;
    }

    @Override
    public String description() {
        return "информация о твоём профиле в боте.";
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) throws AppException {
        String template = """
                Имя: %s
                Описание: %s
                Твой баланс: %d щитов
                В твоей коллекции: %d карточек
                """;
        String notSet = "не задано";
        User user = userService.getByUserId(ctx.userId());
        String bio = user.bio() == null ? notSet : user.bio().value();
        String text = template.formatted(user.playerName().value(), bio, user.balance(), user.cardCount());
        return new CommandStart(Optional.empty(),
                List.of(new Outgoing(ctx.chatId(), new Message(text))));
    }
}
