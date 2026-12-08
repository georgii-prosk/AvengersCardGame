package com.avengers.cardgame.command;

import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InvalidPlayerNameException;
import com.avengers.cardgame.exception.UserAlreadyExistsException;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.service.UserService;

import java.util.List;
import java.util.Objects;

/**
 * Регистрирует пользователя перед запуском команды.
 */
public final class RegisteringCommand implements Command {

    private final Command delegate;
    private final UserService userService;

    public RegisteringCommand(Command delegate, UserService userService) {
        this.delegate = Objects.requireNonNull(delegate, "Command must not be null");
        this.userService = Objects.requireNonNull(userService, "User service must not be null");
    }

    @Override
    public CommandName name() {
        return delegate.name();
    }

    @Override
    public String description() {
        return delegate.description();
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) throws AppException {
        PlayerName name = resolveName(ctx.userName());
        try {
            userService.registerIfAbsent(ctx.userId(), name);
        } catch (UserAlreadyExistsException ignored) {
            // Пользователь уже создан параллельно — это нормально.
        }
        return delegate.start(ctx, args);
    }

    private PlayerName resolveName(String userName) throws InvalidPlayerNameException {
        if (userName != null && !userName.isBlank()) {
            try {
                return PlayerName.of(userName);
            } catch (InvalidPlayerNameException ignored) {
                // Telegram-имя может содержать недопустимые символы — используем запасное.
            }
        }
        return PlayerName.of("Avenger");
    }
}
