package com.avengers.cardgame.command;

import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Многошаговая команда с состояниями и таблицей переходов.
 */
public abstract class StatefulCommand<S, E, D> implements Command {

    private final CommandName name;
    private final String description;
    private final TokenGenerator tokenGenerator;
    private final CallbackCodec callbackCodec;
    private final CommandMessages messages;

    protected StatefulCommand(
            CommandName name,
            String description,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        this.name = Objects.requireNonNull(name, "Command name must not be null");
        this.description = Objects.requireNonNull(description, "Description must not be null");
        this.tokenGenerator = Objects.requireNonNull(tokenGenerator, "Token generator must not be null");
        this.callbackCodec = Objects.requireNonNull(callbackCodec, "Callback codec must not be null");
        this.messages = Objects.requireNonNull(messages, "Messages must not be null");
    }

    /**
     * Возвращает таблицу переходов сценария.
     */
    protected abstract StateMachine<S, E, D, CommandRuntime, Outgoing> machine();

    /**
     * Возвращает разборщик ввода сценария.
     */
    protected abstract EventParser<S, E, D> parser();

    /**
     * Возвращает начальное состояние сценария.
     */
    protected abstract S initialState();

    /**
     * Возвращает начальные данные сценария.
     */
    protected abstract D initialData();

    /**
     * Формирует сообщения для текущего состояния.
     */
    protected abstract List<Outgoing> prompt(S state, D data, CommandRuntime runtime)
            throws AppException;

    /**
     * Обрабатывает ввод, который не удалось разобрать.
     */
    protected List<Outgoing> unparsable(S state, D data, CommandRuntime runtime)
            throws AppException {
        return prompt(state, data, runtime);
    }

    /**
     * Сообщает, что действие недоступно в текущем состоянии.
     */
    protected List<Outgoing> actionUnavailable(CommandContext ctx) {
        return List.of(new Outgoing(ctx.chatId(), new Message(messages.actionUnavailable())));
    }

    /**
     * Выполняет очистку состояния сценария.
     * <p>
     * Вызывается и при явной отмене, и при тихом переходе к другой команде.
     */
    protected void cleanup(CommandContext ctx) {
    }

    /**
     * Формирует сообщения при явной отмене сценария.
     */
    protected List<Outgoing> cancelEffects(CommandContext ctx) {
        cleanup(ctx);
        return List.of(new Outgoing(ctx.chatId(), new Message(messages.cancelled())));
    }

    /**
     * Формирует сообщения при переходе к другой команде.
     * <p>
     * По умолчанию завершает сценарий тихо, но выполняет очистку.
     */
    protected List<Outgoing> switchAwayEffects(CommandContext ctx) {
        cleanup(ctx);
        return List.of();
    }

    protected CommandMessages messages() {
        return messages;
    }

    @Override
    public CommandName name() {
        return name;
    }

    @Override
    public String description() {
        return description;
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) throws AppException {
        Objects.requireNonNull(args, "Arguments must not be null");

        S state = initialState();
        D data = initialData();
        CommandSession<S, E, D> session = new CommandSession<>(
                tokenGenerator.next(),
                name.value(),
                Objects.requireNonNull(machine(), "State machine must not be null"),
                state,
                data,
                Objects.requireNonNull(parser(), "Event parser must not be null"),
                callbackCodec,
                tokenGenerator,
                this
        );
        CommandRuntime runtime = new CommandRuntime(
                ctx, new FlowCallbacks(callbackCodec, session.token()));
        List<Outgoing> effects = prompt(state, data, runtime);
        return new CommandStart(Optional.of(session), effects);
    }
}
