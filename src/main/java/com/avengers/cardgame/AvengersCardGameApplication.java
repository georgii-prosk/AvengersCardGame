package com.avengers.cardgame;

import com.avengers.cardgame.bot.Bot;
import com.avengers.cardgame.bot.CompositeBot;
import com.avengers.cardgame.bot.DiscordBot;
import com.avengers.cardgame.bot.TelegramBot;
import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandRegistration;
import com.avengers.cardgame.command.CommandRegistry;
import com.avengers.cardgame.command.RandomTokenGenerator;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.config.AppConfig;
import com.avengers.cardgame.config.ConfigProvider;
import com.avengers.cardgame.config.ConnectionFactory;
import com.avengers.cardgame.config.DatabaseMigrator;
import com.avengers.cardgame.config.EnvironmentConfigReader;
import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.dialog.DialogService;
import com.avengers.cardgame.dialog.InMemoryDialogSessionStore;
import com.avengers.cardgame.exception.ConfigurationException;
import com.avengers.cardgame.notification.BattleNotificationSender;
import com.avengers.cardgame.notification.BattleNotifier;
import com.avengers.cardgame.notification.DailyNotificationSender;
import com.avengers.cardgame.notification.DailyNotifier;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.repository.BattleHistoryRepository;
import com.avengers.cardgame.repository.BattleRepository;
import com.avengers.cardgame.repository.DeckRepository;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.MarketRepository;
import com.avengers.cardgame.repository.PromoRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.repository.UserRepository;
import com.avengers.cardgame.repository.impl.PostgresBattleHistoryRepository;
import com.avengers.cardgame.repository.impl.PostgresBattleRepository;
import com.avengers.cardgame.repository.impl.PostgresDeckRepository;
import com.avengers.cardgame.repository.impl.PostgresMarketRepository;
import com.avengers.cardgame.repository.impl.PostgresPromoRepository;
import com.avengers.cardgame.repository.impl.PostgresUserCardRepository;
import com.avengers.cardgame.repository.impl.PostgresUserRepository;
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.DeckService;
import com.avengers.cardgame.service.HeroService;
import com.avengers.cardgame.service.MarketService;
import com.avengers.cardgame.service.PromoDraftService;
import com.avengers.cardgame.service.PromoService;
import com.avengers.cardgame.service.UserService;
import com.avengers.cardgame.service.impl.BattleDayProvider;
import com.avengers.cardgame.service.impl.BattleDeckLoader;
import com.avengers.cardgame.service.impl.BattleEngineImpl;
import com.avengers.cardgame.service.impl.BattleGuard;
import com.avengers.cardgame.service.impl.BattleReportFactory;
import com.avengers.cardgame.service.impl.BattleRewardsPolicyImpl;
import com.avengers.cardgame.service.impl.BattleServiceImpl;
import com.avengers.cardgame.service.impl.BotDeckFactory;
import com.avengers.cardgame.service.impl.CardServiceImpl;
import com.avengers.cardgame.service.impl.ConfigAdminAccess;
import com.avengers.cardgame.service.impl.DeckServiceImpl;
import com.avengers.cardgame.service.impl.HeroServiceImpl;
import com.avengers.cardgame.service.impl.MarketServiceImpl;
import com.avengers.cardgame.service.impl.PromoDraftServiceImpl;
import com.avengers.cardgame.service.impl.PromoServiceImpl;
import com.avengers.cardgame.service.impl.UserServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicReference;
import com.avengers.cardgame.scheduler.DailyNotificationTask;
import com.avengers.cardgame.scheduler.TaskScheduler;
import com.avengers.cardgame.repository.impl.InMemoryHeroRepository;

/**
 * Точка входа приложения (Composition Root).
 * Здесь вручную собираются все зависимости: конфигурация, БД, репозитории, сервисы,
 * обработчики команд и запускается сам бот.
 */
public class AvengersCardGameApplication {
    /** Логгер. */
    private final Logger log = LoggerFactory.getLogger(AvengersCardGameApplication.class);

    /**
     * Запускает приложение.
     */
    void main() {
        // 1. Загрузка конфигурации
        ConfigProvider configProvider = new EnvironmentConfigReader();
        AppConfig config;
        try {
            config = configProvider.read();
        } catch (ConfigurationException exception) {
            log.error("Invalid configuration: {}", exception.getMessage());
            return;
        }

        // 2. Инициализация инфраструктуры
        GameConfig gameConfig = config.game();
        new DatabaseMigrator(config.database()).migrate();
        ConnectionFactory connectionFactory = new ConnectionFactory(config.database());

        // 3. Создание репозиториев
        UserRepository userRepository = new PostgresUserRepository(connectionFactory);
        HeroRepository heroRepository = new InMemoryHeroRepository();
        UserCardRepository userCardRepository = new PostgresUserCardRepository(connectionFactory);
        MarketRepository marketRepository = new PostgresMarketRepository(connectionFactory);
        PromoRepository promoRepository = new PostgresPromoRepository(connectionFactory);
        DeckRepository deckRepository = new PostgresDeckRepository(connectionFactory);
        BattleRepository battleRepository = new PostgresBattleRepository(connectionFactory);
        BattleHistoryRepository battleHistoryRepository =
                new PostgresBattleHistoryRepository(connectionFactory);

        // 4. Создание сервисов
        UserService userService = new UserServiceImpl(userRepository);
        HeroService heroService = new HeroServiceImpl(heroRepository, new Random());
        DeckService deckService = new DeckServiceImpl(deckRepository, userCardRepository);
        CardService cardService = new CardServiceImpl(userService, userCardRepository,
                deckService, heroService, heroRepository, gameConfig.dailyCooldown(),
                gameConfig.rarityConfigs(), new Random(), Clock.systemUTC());
        MarketService marketService = new MarketServiceImpl(userRepository, marketRepository,
                heroRepository, userCardRepository, deckService,
                gameConfig.marketCommission().percent(), gameConfig.rarityConfigs());
        PromoService promoService = new PromoServiceImpl(
                promoRepository, heroService, Clock.systemUTC());
        PromoDraftService promoDraftService = new PromoDraftServiceImpl(
                promoService, gameConfig.promo());
        AdminAccess adminAccess = new ConfigAdminAccess(config.adminIds());
        BattleRenderer battleRenderer = new BattleRenderer(gameConfig.currencyEmoji());
        AtomicReference<Bot> messageSenderRef = new AtomicReference<>();
        BattleNotifier battleNotifier = new BattleNotificationSender(
                battleRenderer, messageSenderRef::get);
        BattleService battleService = new BattleServiceImpl(
                battleRepository,
                battleHistoryRepository,
                new BattleDeckLoader(deckService, heroRepository),
                userService,
                new BattleEngineImpl(
                        gameConfig.battle().critChancePercent(),
                        gameConfig.battle().critMultiplier(),
                        new Random()),
                new BotDeckFactory(heroService, new Random()),
                new BattleRewardsPolicyImpl(gameConfig.battle()),
                battleNotifier,
                new BattleReportFactory(
                        gameConfig.battle().dailyPvpRewardLimit(),
                        gameConfig.battle().dailyBotRewardLimit()),
                new BattleDayProvider(
                        gameConfig.battle().dayStartHour(), Clock.systemUTC()),
                new BattleGuard(),
                gameConfig.battle().initialRating(),
                gameConfig.battle().dailyBotRewardLimit(),
                gameConfig.battle().battleCooldownSeconds(),
                gameConfig.battle().antiFarmCooldownSeconds(),
                Clock.systemUTC(),
                new Random());

        // 5. Настройка обработки команд
        CommandMessages commandMessages = new CommandMessages();
        CallbackCodec callbackCodec = new CallbackCodec();
        TokenGenerator tokenGenerator = new RandomTokenGenerator(new SecureRandom());
        CommandRegistration registration = new CommandRegistration(
                userService, cardService, marketService, promoService, promoDraftService,
                adminAccess, userCardRepository, heroRepository, deckService, battleService,
                battleRenderer, gameConfig, tokenGenerator, callbackCodec, commandMessages);
        CommandRegistry registry = registration.registry();

        DialogService dialogService = new DialogService(
                registry,
                new InMemoryDialogSessionStore(),
                callbackCodec,
                commandMessages,
                Clock.systemUTC(),
                gameConfig.dialogTtl()
        );
        TelegramBot bot = new TelegramBot(config.botToken(), dialogService);

        // Discord подключается дополнительно, если задан его токен
        DiscordBot discordBot = startDiscordBot(config.discordToken(), dialogService);

        List<Bot> activeBots = new ArrayList<>();
        activeBots.add(bot);
        if (discordBot != null) {
            activeBots.add(discordBot);
        }
        Bot notificationBot = activeBots.size() == 1
                ? activeBots.get(0)
                : new CompositeBot(activeBots);
        messageSenderRef.set(notificationBot);
        DailyNotifier dailyNotifier = new DailyNotificationSender(notificationBot);

        // 6. Настройка планировщика фоновых задач
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
        TaskScheduler taskScheduler = new TaskScheduler(executor);
        DailyNotificationTask dailyNotificationTask = new DailyNotificationTask(
                userRepository, dailyNotifier, gameConfig.dailyCooldown(), Clock.systemUTC()
        );

        taskScheduler.scheduleWithFixedDelay(dailyNotificationTask, gameConfig.notificationInterval());
        taskScheduler.scheduleWithFixedDelay(dialogService::cleanupExpired, gameConfig.dialogTtl());

        // Корректная остановка планировщика и Discord при выключении приложения
        Runtime.getRuntime().addShutdownHook(
                new Thread(taskScheduler::stop, "scheduler-shutdown")
        );
        if (discordBot != null) {
            Runtime.getRuntime().addShutdownHook(
                    new Thread(discordBot::stop, "discord-shutdown")
            );
        }

        // 7. Запуск бота
        startBot(config.botToken(), bot);
    }

    /**
     * Подключает Discord-бота, если задан токен.
     *
     * @param token         токен Discord-бота, может быть {@code null}
     * @param dialogService обработчик диалогов
     * @return запущенный бот или {@code null}, если Discord отключён или не запустился
     */
    private DiscordBot startDiscordBot(String token, DialogService dialogService) {
        if (token == null) {
            log.info("Discord bot is disabled: DISCORD_TOKEN is not set");
            return null;
        }
        DiscordBot discordBot = new DiscordBot(token, dialogService);
        try {
            discordBot.start();
            return discordBot;
        } catch (RuntimeException exception) {
            log.error("Failed to start Discord bot", exception);
            return null;
        }
    }

    /**
     * Регистрирует бота в Telegram и блокирует текущий поток,
     * поддерживая работу приложения до его принудительной остановки.
     */
    private void startBot(String botToken, TelegramBot bot) {
        try (TelegramBotsLongPollingApplication application = new TelegramBotsLongPollingApplication()) {
            application.registerBot(botToken, bot);
            log.info("AvengersCardGame bot started");
            Thread.currentThread().join();
        } catch (InterruptedException exception) {
            log.warn("Main thread was interrupted", exception);
            Thread.currentThread().interrupt();
        } catch (Exception exception) {
            log.error("Unexpected error while running the bot", exception);
        }
    }
}