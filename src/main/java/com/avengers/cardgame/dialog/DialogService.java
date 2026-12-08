package com.avengers.cardgame.dialog;

import com.avengers.cardgame.command.ActiveCommand;
import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandRegistry;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Единая точка обработки ввода: корневой автомат диалога и активные команды.
 */
public final class DialogService {

    private static final int LOCK_STRIPES = 64;

    private final Logger log = LoggerFactory.getLogger(getClass());

    private final CommandRegistry commands;
    private final DialogSessionStore store;
    private final CallbackCodec callbackCodec;
    private final CommandMessages messages;
    private final Clock clock;
    private final Duration ttl;
    private final Object[] locks = new Object[LOCK_STRIPES];
    private final StateMachine<DialogState, DialogEvent, DialogData, CommandContext, Outgoing> machine;

    public DialogService(
            CommandRegistry commands,
            DialogSessionStore store,
            CallbackCodec callbackCodec,
            CommandMessages messages,
            Clock clock,
            Duration ttl
    ) {
        this.commands = Objects.requireNonNull(commands, "Command registry must not be null");
        this.store = Objects.requireNonNull(store, "Dialog session store must not be null");
        this.callbackCodec = Objects.requireNonNull(callbackCodec, "Callback codec must not be null");
        this.messages = Objects.requireNonNull(messages, "Command messages must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.ttl = Objects.requireNonNull(ttl, "TTL must not be null");
        for (int index = 0; index < locks.length; index++) {
            locks[index] = new Object();
        }
        this.machine = buildMachine();
    }

    /**
     * Обрабатывает ввод пользователя и возвращает сообщения для отправки.
     */
    public List<Outgoing> handle(
            long userId,
            long chatId,
            @Nullable String userName,
            UserInput input
    ) {
        synchronized (lockFor(userId)) {
            Instant now = clock.instant();
            Optional<DialogSession> currentSession = store.findByUser(userId);
            boolean expired = currentSession
                    .map(session -> isExpired(session, now))
                    .orElse(false);
            if (expired) {
                store.remove(userId);
            }

            CommandContext ctx = new CommandContext(userId, chatId, userName);

            DialogEvent event;
            if (input.source() == UserInput.Source.CALLBACK) {
                Optional<CallbackData> callback = callbackCodec.decode(input.raw());
                if (callback.isEmpty()) {
                    return List.of(expiredMessage(ctx));
                }

                Optional<DialogSession> session = store.findByUser(userId);
                if (session.isEmpty()) {
                    return List.of(expiredMessage(ctx));
                }

                ActiveCommand active = session.get().data().activeCommand();
                if (active == null || !active.token().equals(callback.get().token())) {
                    return List.of(expiredMessage(ctx));
                }

                UserInput callbackInput = new UserInput(
                        UserInput.Source.CALLBACK, input.raw(), callback);
                event = new DialogEvent.DataEntered(callbackInput);
            } else {
                Optional<Command> command = commands.find(input.raw());
                if (command.isPresent()) {
                    event = new DialogEvent.CommandEntered(command.get(), input.arguments());
                } else if (expired) {
                    return List.of(expiredMessage(ctx));
                } else {
                    Optional<DialogSession> session = store.findByUser(userId);
                    boolean active = session
                            .map(value -> value.state() == DialogState.AWAITING_DATA
                                    && value.data().activeCommand() != null)
                            .orElse(false);
                    if (active && input.raw().trim().startsWith("/")) {
                        return List.of(new Outgoing(ctx.chatId(),
                                new Message(messages.unknownCommand())));
                    }
                    event = new DialogEvent.DataEntered(input);
                }
            }

            DialogSession session = store.findByUser(userId)
                    .orElseGet(() -> new DialogSession(
                            userId, DialogState.AWAITING_COMMAND, new DialogData(null), now));

            try {
                Optional<TransitionResult<DialogState, DialogData, Outgoing>> result =
                        machine.fire(session.state(), session.data(), event, ctx);
                if (result.isEmpty()) {
                    saveCurrent(session, now);
                    return List.of(new Outgoing(ctx.chatId(),
                            new Message(messages.actionUnavailable())));
                }

                TransitionResult<DialogState, DialogData, Outgoing> transition = result.get();
                if (transition.nextState().isEmpty()) {
                    store.remove(userId);
                } else {
                    store.save(new DialogSession(
                            userId, transition.nextState().get(), transition.data(), now));
                }
                return transition.effects();
            } catch (RuntimeException exception) {
                log.error("Unexpected error while handling dialog input for user {}", userId, exception);
                saveCurrent(session, now);
                return List.of(new Outgoing(ctx.chatId(), new Message(messages.error())));
            }
        }
    }

    private StateMachine<DialogState, DialogEvent, DialogData, CommandContext, Outgoing> buildMachine() {
        return new StateMachineBuilder<DialogState, DialogEvent, DialogData, CommandContext, Outgoing>()
                .from(DialogState.AWAITING_COMMAND)
                    .on(DialogEvent.CommandEntered.class,
                            (state, data, event, ctx) -> startCommand(data, event, ctx))
                    .on(DialogEvent.DataEntered.class,
                            (state, data, event, ctx) -> new TransitionResult<>(
                                    Optional.of(DialogState.AWAITING_COMMAND),
                                    new DialogData(null),
                                    List.of(new Outgoing(ctx.chatId(),
                                            new Message(messages.unknownCommand())))))
                .from(DialogState.AWAITING_DATA)
                    .on(DialogEvent.DataEntered.class,
                            (state, data, event, ctx) -> handleActive(data, event, ctx))
                    .on(DialogEvent.CommandEntered.class,
                            (state, data, event, ctx) -> startCommand(data, event, ctx))
                .build();
    }

    private TransitionResult<DialogState, DialogData, Outgoing> startCommand(
            DialogData data,
            DialogEvent.CommandEntered event,
            CommandContext ctx
    ) {
        List<Outgoing> effects = new ArrayList<>();
        if (data.activeCommand() != null) {
            ActiveCommand active = data.activeCommand();
            if (isCancelCommand(event.command())) {
                effects.addAll(active.cancel(ctx).effects());
            } else {
                effects.addAll(active.switchAway(ctx).effects());
            }
        }

        try {
            CommandStart start = event.command().start(ctx, event.args());
            effects.addAll(start.effects());
            if (start.activeCommand().isPresent()) {
                return new TransitionResult<>(
                        Optional.of(DialogState.AWAITING_DATA),
                        new DialogData(start.activeCommand().get()),
                        effects);
            }
            return new TransitionResult<>(
                    Optional.of(DialogState.AWAITING_COMMAND),
                    new DialogData(null),
                    effects);
        } catch (AppException exception) {
            log.error("Domain error while starting command {}", event.command().name().value(), exception);
            effects.add(new Outgoing(ctx.chatId(), new Message(messages.error())));
            return new TransitionResult<>(
                    Optional.of(DialogState.AWAITING_COMMAND),
                    new DialogData(null),
                    effects);
        }
    }

    private TransitionResult<DialogState, DialogData, Outgoing> handleActive(
            DialogData data,
            DialogEvent.DataEntered event,
            CommandContext ctx
    ) {
        ActiveCommand active = data.activeCommand();
        if (active == null) {
            return new TransitionResult<>(
                    Optional.of(DialogState.AWAITING_COMMAND),
                    new DialogData(null),
                    List.of(new Outgoing(ctx.chatId(), new Message(messages.sessionExpired()))));
        }

        try {
            CommandOutcome outcome = active.handle(ctx, event.input());
            if (outcome.next().isPresent()) {
                return new TransitionResult<>(
                        Optional.of(DialogState.AWAITING_DATA),
                        new DialogData(outcome.next().get()),
                        outcome.effects());
            }
            return new TransitionResult<>(
                    Optional.of(DialogState.AWAITING_COMMAND),
                    new DialogData(null),
                    outcome.effects());
        } catch (AppException exception) {
            log.error("Domain error while handling command {}", active.name(), exception);
            return new TransitionResult<>(
                    Optional.of(DialogState.AWAITING_DATA),
                    data,
                    List.of(new Outgoing(ctx.chatId(), new Message(messages.error()))));
        }
    }

    /**
     * Удаляет все истёкшие сессии. Вызывается фоновой задачей планировщика.
     */
    public void cleanupExpired() {
        store.removeExpired(clock.instant(), ttl);
    }

    private boolean isExpired(DialogSession session, Instant now) {
        return !session.updatedAt().plus(ttl).isAfter(now);
    }

    private void saveCurrent(DialogSession session, Instant now) {
        store.save(new DialogSession(session.userId(), session.state(), session.data(), now));
    }

    private Outgoing expiredMessage(CommandContext ctx) {
        return new Outgoing(ctx.chatId(), new Message(messages.sessionExpired()));
    }

    private boolean isCancelCommand(Command command) {
        return "/cancel".equalsIgnoreCase(command.name().value());
    }

    private Object lockFor(long userId) {
        return locks[Math.floorMod(Long.hashCode(userId), locks.length)];
    }
}
