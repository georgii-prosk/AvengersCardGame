package com.avengers.cardgame.command;

import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;

import java.time.Clock;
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
    private final Clock clock;
    private final CommandMessages messages;
    private StateMachine<S, E, D, CommandRuntime, Outgoing> machine;
    private EventParser<S, E, D> parser;

    protected StatefulCommand(
            CommandName name,
            String description,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            Clock clock,
            CommandMessages messages
    ) {
        this.name = Objects.requireNonNull(name, "Command name must not be null");
        this.description = Objects.requireNonNull(description, "Description must not be null");
        this.tokenGenerator = Objects.requireNonNull(tokenGenerator, "Token generator must not be null");
        this.callbackCodec = Objects.requireNonNull(callbackCodec, "Callback codec must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.messages = Objects.requireNonNull(messages, "Messages must not be null");
    }

    /**
     * Настраивает состояния и разбор ввода команды.
     */
    protected final void initialize(
            StateMachine<S, E, D, CommandRuntime, Outgoing> machine,
            EventParser<S, E, D> parser
    ) {
        if (this.machine != null || this.parser != null) {
            throw new IllegalStateException("Command is already initialized");
        }
        this.machine = Objects.requireNonNull(machine, "State machine must not be null");
        this.parser = Objects.requireNonNull(parser, "Event parser must not be null");
    }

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
     * Формирует сообщения при отмене сценария.
     */
    protected List<Outgoing> cancelEffects(CommandContext ctx) {
        return List.of(new Outgoing(ctx.chatId(), new Message(messages.cancelled())));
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
        if (machine == null || parser == null) {
            throw new IllegalStateException("Command is not initialized: " + name.value());
        }

        S state = initialState();
        D data = initialData();
        CommandSession<S, E, D> session = new CommandSession<>(
                tokenGenerator.next(),
                ctx.userId(),
                name.value(),
                machine,
                state,
                data,
                parser,
                callbackCodec,
                clock,
                this,
                clock.instant()
        );
        CommandRuntime runtime = new CommandRuntime(
                ctx, new FlowCallbacks(callbackCodec, session.token()));
        List<Outgoing> effects = prompt(state, data, runtime);
        return new CommandStart(Optional.of(session), effects);
    }
}
