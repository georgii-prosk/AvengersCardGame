package com.avengers.cardgame.command.commands.setbio;

import java.util.List;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.StatefulCommand;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.InvalidBioException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Bio;
import com.avengers.cardgame.service.UserService;

import java.util.Optional;

/**
 * Команда /setbio: команда, затем отдельное сообщение с описанием.
 */
public final class SetBioCommand extends StatefulCommand<
        SetBioCommand.State, SetBioCommand.Event, SetBioCommand.Data> {

    public enum State {
        AWAIT_BIO
    }

    public record Event(String value) {
    }

    public record Data() {
    }

    private final UserService userService;
    private final String promptText = "📝 Введите новое описание профиля (до 256 символов).";
    private final String errorText = "Вы ввели некорректное описание профиля. "
            + "Допустимо использовать до 256 символов латиницей или кириллицей "
            + "+ эмодзи и знаков препинания, пробелов, цифр, спецсимволы "
            + "(/|\\<>@#$%^&*(){}[]`~;:'\"-_=+).";
    private final String successPrefix = "Вы обновили описание своего профиля на ";
    private final StateMachine<State, Event, Data, CommandRuntime, Outgoing> machine;
    private final EventParser<State, Event, Data> parser;

    public SetBioCommand(
            UserService userService,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        super(new CommandName("/setbio"), "обновить описание профиля.",
                tokenGenerator, callbackCodec, messages);
        this.userService = userService;
        this.machine = buildMachine();
        this.parser = (state, data, input) -> parse(input);
    }

    @Override
    protected StateMachine<State, Event, Data, CommandRuntime, Outgoing> machine() {
        return machine;
    }

    @Override
    protected EventParser<State, Event, Data> parser() {
        return parser;
    }

    private StateMachine<State, Event, Data, CommandRuntime, Outgoing> buildMachine() {
        return new StateMachineBuilder<State, Event, Data, CommandRuntime, Outgoing>()
                .from(State.AWAIT_BIO)
                    .on(Event.class, (state, data, event, runtime) -> {
                        try {
                            Bio newBio = Bio.of(event.value());
                            userService.updateBio(runtime.userId(), newBio);
                            Message success = new Message(successPrefix + newBio.value());
                            return new TransitionResult<>(
                                    Optional.empty(), data,
                                    List.of(new Outgoing(runtime.chatId(), success)));
                        } catch (InvalidBioException exception) {
                            return new TransitionResult<>(
                                    Optional.of(State.AWAIT_BIO), data,
                                    List.of(new Outgoing(runtime.chatId(), new Message(errorText)),
                                            new Outgoing(runtime.chatId(), new Message(promptText))));
                        } catch (UserNotFoundException exception) {
                            return new TransitionResult<>(
                                    Optional.of(State.AWAIT_BIO), data,
                                    List.of(new Outgoing(runtime.chatId(),
                                            new Message(messages().error()))));
                        }
                    })
                .build();
    }

    private Optional<Event> parse(UserInput input) {
        if (input.source() == UserInput.Source.CALLBACK) {
            return Optional.empty();
        }
        return Optional.of(new Event(input.raw().trim()));
    }

    @Override
    protected State initialState() {
        return State.AWAIT_BIO;
    }

    @Override
    protected Data initialData() {
        return new Data();
    }

    @Override
    protected List<Outgoing> prompt(State state, Data data, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(), new Message(promptText)));
    }
}
