package com.avengers.cardgame.command;

import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Outgoing;

import java.util.List;
import java.util.Optional;

/**
 * Текущее выполнение многошаговой команды.
 */
final class CommandSession<S, E, D> implements ActiveCommand {

    private final String token;
    private final String name;
    private final StateMachine<S, E, D, CommandRuntime, Outgoing> machine;
    private final S state;
    private final D data;
    private final EventParser<S, E, D> parser;
    private final CallbackCodec callbackCodec;
    private final TokenGenerator tokenGenerator;
    private final StatefulCommand<S, E, D> owner;

    CommandSession(
            String token,
            String name,
            StateMachine<S, E, D, CommandRuntime, Outgoing> machine,
            S state,
            D data,
            EventParser<S, E, D> parser,
            CallbackCodec callbackCodec,
            TokenGenerator tokenGenerator,
            StatefulCommand<S, E, D> owner
    ) {
        this.token = token;
        this.name = name;
        this.machine = machine;
        this.state = state;
        this.data = data;
        this.parser = parser;
        this.callbackCodec = callbackCodec;
        this.tokenGenerator = tokenGenerator;
        this.owner = owner;
    }

    @Override
    public String token() {
        return token;
    }

    @Override
    public String name() {
        return name;
    }

    private FlowCallbacks callbacks(String sessionToken) {
        return new FlowCallbacks(callbackCodec, sessionToken);
    }

    @Override
    public CommandOutcome handle(CommandContext ctx, UserInput input) throws AppException {
        String nextToken = tokenGenerator.next();
        CommandRuntime runtime = new CommandRuntime(ctx, callbacks(nextToken));

        Optional<E> event = parser.parse(state, data, input);
        if (event.isEmpty()) {
            return new CommandOutcome(
                    Optional.of(nextSession(nextToken, state, data)),
                    owner.unparsable(state, data, runtime));
        }

        Optional<TransitionResult<S, D, Outgoing>> transition =
                machine.fire(state, data, event.get(), runtime);
        if (transition.isEmpty()) {
            return new CommandOutcome(
                    Optional.of(nextSession(nextToken, state, data)),
                    owner.actionUnavailable(ctx));
        }

        TransitionResult<S, D, Outgoing> result = transition.get();
        if (result.nextState().isEmpty()) {
            return new CommandOutcome(Optional.empty(), result.effects());
        }

        return new CommandOutcome(
                Optional.of(nextSession(nextToken, result.nextState().get(), result.data())),
                result.effects());
    }

    private CommandSession<S, E, D> nextSession(String nextToken, S nextState, D nextData) {
        return new CommandSession<>(
                nextToken,
                name,
                machine,
                nextState,
                nextData,
                parser,
                callbackCodec,
                tokenGenerator,
                owner);
    }

    @Override
    public CommandOutcome cancel(CommandContext ctx) {
        List<Outgoing> effects = owner.cancelEffects(ctx);
        return new CommandOutcome(Optional.empty(), effects);
    }

    @Override
    public CommandOutcome switchAway(CommandContext ctx) {
        List<Outgoing> effects = owner.switchAwayEffects(ctx);
        return new CommandOutcome(Optional.empty(), effects);
    }
}
