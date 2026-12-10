package com.avengers.cardgame.command.commands.deck;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.fakes.InMemoryDeckRepository;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.fakes.InMemoryMarketRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.service.DeckService;
import com.avengers.cardgame.service.impl.DeckServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Тесты для {@link DeckCommand}.
 */
class DeckCommandTest {

    private static final long USER_ID = 1L;
    private static final long HERO_ID = 10L;
    private static final long CHAT_ID = 100L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private final CallbackCodec codec = new CallbackCodec();
    private DeckService deckService;
    private DeckCommand command;

    @BeforeEach
    void setUp() throws Exception {
        InMemoryUserRepository users = new InMemoryUserRepository();
        users.save(TestUser.of(
                USER_ID, PlayerName.of("Player"), null, 0, 0, 0, NOW, NOW));
        InMemoryUserCardRepository cards = new InMemoryUserCardRepository(users);
        cards.addCard(USER_ID, HERO_ID);

        InMemoryHeroRepository heroes = new InMemoryHeroRepository();
        heroes.save(new Hero(HERO_ID, "Hero", HeroRarity.COMMON, 10, 10, 10, ""));
        InMemoryMarketRepository market = new InMemoryMarketRepository(users, cards);
        deckService = new DeckServiceImpl(
                new InMemoryDeckRepository(users, cards, market), cards);
        command = new DeckCommand(
                deckService, heroes, () -> "token", codec, new CommandMessages());
    }

    @Test
    @DisplayName("Показывает пустую колоду и кнопки слотов")
    void startsWithDeck() throws Exception {
        CommandStart start = command.start(context(), List.of());

        Assertions.assertTrue(start.activeCommand().isPresent());
        String text = message(start.effects());
        Assertions.assertTrue(text.contains("Твоя колода"));
        Assertions.assertTrue(text.contains("— пусто —"));
        Assertions.assertNotNull(findCallback(start.effects(), "slot"));
    }

    @Test
    @DisplayName("Открывает выбор карточки для слота")
    void opensCardChoice() throws Exception {
        CommandStart start = command.start(context(), List.of());

        CommandOutcome outcome = handle(start, findCallback(start.effects(), "slot"));

        Assertions.assertTrue(outcome.next().isPresent());
        String text = message(outcome.effects());
        Assertions.assertTrue(text.contains("Слот 1"));
        Assertions.assertTrue(text.contains("Hero"));
        Assertions.assertNotNull(findCallback(outcome.effects(), "card"));
    }

    @Test
    @DisplayName("Ставит выбранную карточку в слот")
    void picksCard() throws Exception {
        CommandStart start = command.start(context(), List.of());
        CommandOutcome choices = handle(
                start, findCallback(start.effects(), "slot"));

        CommandOutcome outcome = handle(
                choices, findCallback(choices.effects(), "card"));

        Deck deck = deckService.getDeck(USER_ID);
        Assertions.assertEquals(HERO_ID, deck.heroIdAt(1).orElseThrow());
        Assertions.assertTrue(message(outcome.effects()).contains("Hero"));
    }

    @Test
    @DisplayName("Очищает заполненный слот")
    void clearsSlot() throws Exception {
        deckService.setSlot(USER_ID, 1, HERO_ID);
        CommandStart start = command.start(context(), List.of());

        CommandOutcome outcome = handle(
                start, findCallback(start.effects(), "clear"));

        Assertions.assertTrue(deckService.getDeck(USER_ID).heroIdAt(1).isEmpty());
        Assertions.assertTrue(message(outcome.effects()).contains("— пусто —"));
    }

    @Test
    @DisplayName("Возвращается из выбора карточки к колоде")
    void returnsToDeck() throws Exception {
        CommandStart start = command.start(context(), List.of());
        CommandOutcome choices = handle(
                start, findCallback(start.effects(), "slot"));

        CommandOutcome outcome = handle(
                choices, findCallback(choices.effects(), "back"));

        Assertions.assertTrue(message(outcome.effects()).contains("Твоя колода"));
    }

    private CommandOutcome handle(CommandStart start, String callbackData) throws Exception {
        return start.activeCommand().orElseThrow().handle(
                context(), callbackInput(callbackData));
    }

    private CommandOutcome handle(CommandOutcome outcome, String callbackData) throws Exception {
        return outcome.next().orElseThrow().handle(
                context(), callbackInput(callbackData));
    }

    private String findCallback(List<Outgoing> effects, String action) {
        return effects.stream()
                .flatMap(outgoing -> outgoing.message().buttons().stream())
                .flatMap(List::stream)
                .map(Button::callbackData)
                .filter(Objects::nonNull)
                .filter(data -> codec.decode(data)
                        .map(callback -> action.equals(callback.action()))
                        .orElse(false))
                .findFirst()
                .orElseThrow();
    }

    private UserInput callbackInput(String data) {
        CallbackData callback = codec.decode(data).orElseThrow();
        return new UserInput(UserInput.Source.CALLBACK, data, Optional.of(callback));
    }

    private CommandContext context() {
        return new CommandContext(USER_ID, CHAT_ID, "Player");
    }

    private String message(List<Outgoing> effects) {
        return effects.getFirst().message().text();
    }
}
