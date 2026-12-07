package com.avengers.cardgame.command;

import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Outgoing;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Текущее выполнение многошаговой команды.
 */
final class CommandSession<S, E, D> implements ActiveCommand {

    private final String token;
    private final long userId;
    private final String name;
    private final StateMachine<S, E, D, CommandRuntime, Outgoing> machine;
    private final S state;
    private final D data;
    private final EventParser<S, E, D> parser;
    private final CallbackCodec callbackCodec;
    private final Clock clock;
    private final StatefulCommand<S, E, D> owner;
    private final Instant updatedAt;

    CommandSession(
            String token,
            long userId,
            String name,
            StateMachine<S, E, D, CommandRuntime, Outgoing> machine,
            S state,
            D data,
            EventParser<S, E, D> parser,
            CallbackCodec callbackCodec,
            Clock clock,
            StatefulCommand<S, E, D> owner,
            Instant updatedAt
    ) {
        this.token = token;
        this.userId = userId;
        this.name = name;
        this.machine = machine;
        this.state = state;
        this.data = data;
        this.parser = parser;
        this.callbackCodec = callbackCodec;
        this.clock = clock;
        this.owner = owner;
        this.updatedAt = updatedAt;
    }

    @Override
    public String token() {
        return token;
    }

    @Override
    public long userId() {
        return userId;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Instant updatedAt() {
        return updatedAt;
    }

    public S state() {
        return state;
    }

    public D data() {
        return data;
    }

    public FlowCallbacks callbacks() {
        return new FlowCallbacks(callbackCodec, token);
    }

    @Override
    public CommandOutcome handle(CommandContext ctx, UserInput input) throws AppException {
        Optional<E> event = parser.parse(state, data, input);
        CommandRuntime runtime = new CommandRuntime(ctx, callbacks());
        if (event.isEmpty()) {
            return new CommandOutcome(Optional.of(this),
                    owner.unparsable(state, data, runtime));
        }

        Optional<TransitionResult<S, D, Outgoing>> transition =
                machine.fire(state, data, event.get(), runtime);
        if (transition.isEmpty()) {
            return new CommandOutcome(Optional.of(this),
                    owner.actionUnavailable(ctx));
        }

        TransitionResult<S, D, Outgoing> result = transition.get();
        if (result.nextState().isEmpty()) {
            return new CommandOutcome(Optional.empty(), result.effects());
        }

        CommandSession<S, E, D> next = new CommandSession<>(
                token,
                userId,
                name,
                machine,
                result.nextState().get(),
                result.data(),
                parser,
                callbackCodec,
                clock,
                owner,
                clock.instant()
        );
        return new CommandOutcome(Optional.of(next), result.effects());
    }

    @Override
    public CommandOutcome cancel(CommandContext ctx) {
        List<Outgoing> effects = owner.cancelEffects(ctx);
        return new CommandOutcome(Optional.empty(), effects);
    }
}
