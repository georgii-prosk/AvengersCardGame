package com.avengers.cardgame.config;

import com.avengers.cardgame.exception.ConfigurationException;
import com.avengers.cardgame.exception.InvalidConfigurationException;
import com.avengers.cardgame.exception.MissingEnvironmentVariableException;
import com.avengers.cardgame.model.HeroRarity;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Реализация {@link ConfigProvider}, читающая конфигурацию из переменных окружения.
 */
public class EnvironmentConfigReader implements ConfigProvider {
    /** Имя переменной окружения с токеном Telegram-бота. */
    private static final String BOT_TOKEN = "BOT_TOKEN";

    /** Имя необязательной переменной окружения с токеном Discord-бота. */
    private static final String DISCORD_TOKEN = "DISCORD_TOKEN";

    /** Имя переменной окружения с JDBC URL базы данных. */
    private static final String DB_URL = "DB_URL";

    /** Имя переменной окружения с именем пользователя БД. */
    private static final String DB_USER = "DB_USER";

    /** Имя переменной окружения с паролем БД. */
    private static final String DB_PASSWORD = "DB_PASSWORD";

    /** Имя переменной окружения со списком администраторов (CSV из Telegram ID). */
    private static final String ADMIN_IDS = "ADMIN_IDS";

    /** Имя переменной окружения с временем кулдауна ежедневной награды (в минутах). */
    private static final String DAILY_COOLDOWN_MINUTES = "DAILY_COOLDOWN_MINUTES";

    /** Имя переменной окружения с интервалом проверки уведомлений (в минутах). */
    private static final String NOTIFICATION_INTERVAL_MINUTES = "DAILY_NOTIFICATION_INTERVAL_MINUTES";

    /** Имя переменной окружения с названием игровой валюты. */
    private static final String CURRENCY_NAME = "CURRENCY_NAME";

    /** Имя переменной окружения с эмодзи игровой валюты. */
    private static final String CURRENCY_EMOJI = "CURRENCY_EMOJI";

    /** Имя переменной окружения с эмодзи игровых кусочков. */
    private static final String SHARDS_EMOJI = "SHARDS_EMOJI";

    /** Имя переменной окружения с комиссией рынка (в процентах). */
    private static final String MARKET_COMMISSION_PERCENT = "MARKET_COMMISSION_PERCENT";

    /** Имя переменной окружения с валютой за победу атакующего в PvP. */
    private static final String PVP_ATTACK_WIN_GEMS = "PVP_ATTACK_WIN_GEMS";

    /** Имя переменной окружения с валютой за поражение атакующего в PvP. */
    private static final String PVP_ATTACK_LOSS_GEMS = "PVP_ATTACK_LOSS_GEMS";

    /** Имя переменной окружения с валютой за победу защищающегося в PvP. */
    private static final String PVP_DEFENSE_WIN_GEMS = "PVP_DEFENSE_WIN_GEMS";

    /** Имя переменной окружения с рейтингом нового игрока. */
    private static final String BATTLE_INITIAL_RATING = "BATTLE_INITIAL_RATING";

    /** Имя переменной окружения с изменением рейтинга атакующего за победу. */
    private static final String PVP_WIN_RATING = "PVP_WIN_RATING";

    /** Имя переменной окружения с изменением рейтинга атакующего за поражение. */
    private static final String PVP_LOSS_RATING = "PVP_LOSS_RATING";

    /** Имя переменной окружения с изменением рейтинга защищающегося за победу. */
    private static final String PVP_DEFENSE_WIN_RATING = "PVP_DEFENSE_WIN_RATING";

    /** Имя переменной окружения с суточным лимитом награждаемых PvP-атак. */
    private static final String DAILY_PVP_REWARD_LIMIT = "DAILY_PVP_REWARD_LIMIT";

    /** Имя переменной окружения с суточным лимитом награждаемых побед над ботами. */
    private static final String DAILY_BOT_REWARD_LIMIT = "DAILY_BOT_REWARD_LIMIT";

    /** Имя переменной окружения с часом UTC начала игровых суток. */
    private static final String BATTLE_DAY_START_HOUR = "BATTLE_DAY_START_HOUR";

    /** Имя переменной окружения с шансом критического удара (в процентах). */
    private static final String BATTLE_CRIT_CHANCE_PERCENT = "BATTLE_CRIT_CHANCE_PERCENT";

    /** Имя переменной окружения с множителем критического удара. */
    private static final String BATTLE_CRIT_MULTIPLIER = "BATTLE_CRIT_MULTIPLIER";

    /** Имя переменной окружения с JSON-описанием уровней ботов. */
    private static final String BOT_LEVELS = "BOT_LEVELS";

    /** Имя переменной окружения с кулдауном между боями в секундах. */
    private static final String BATTLE_COOLDOWN_SECONDS = "BATTLE_COOLDOWN_SECONDS";

    /** Имя переменной окружения с окном защиты от фарма одного соперника. */
    private static final String BATTLE_ANTI_FARM_SECONDS = "BATTLE_ANTI_FARM_SECONDS";

    /** Имя переменной окружения с максимальным числом наград в промокоде. */
    private static final String PROMO_MAX_REWARDS = "PROMO_MAX_REWARDS";

    /** Имя переменной окружения со временем жизни диалоговой сессии (в минутах). */
    private static final String DIALOG_TTL_MINUTES = "DIALOG_TTL_MINUTES";

    /** Значение кулдауна по умолчанию (1440 минут = 24 часа). */
    private static final long DEFAULT_DAILY_COOLDOWN_MINUTES = 1440;

    /** Значение интервала уведомлений по умолчанию (30 минут). */
    private static final long DEFAULT_NOTIFICATION_INTERVAL_MINUTES = 30;

    /** Время жизни диалоговой сессии по умолчанию (30 минут). */
    private static final long DEFAULT_DIALOG_TTL_MINUTES = 30;

    /** Название валюты по умолчанию. */
    private static final String DEFAULT_CURRENCY_NAME = "Кристаллы";

    /** Эмодзи валюты по умолчанию. */
    private static final String DEFAULT_CURRENCY_EMOJI = "💎";

    /** Эмодзи кусочков по умолчанию. */
    private static final String DEFAULT_SHARDS_EMOJI = "🧩";

    /** Комиссия рынка по умолчанию (в процентах). */
    private static final int DEFAULT_MARKET_COMMISSION_PERCENT = 5;

    /** Максимально допустимое количество минут, чтобы избежать переполнения при создании Duration. */
    private static final long MAX_DURATION_MINUTES = Long.MAX_VALUE / 60_000_000L;

    /** Источник значений переменных окружения. */
    private final Map<String, String> envSource;

    /** Читатель JSON-описания уровней ботов. */
    private final ObjectMapper objectMapper;

    /**
     * Создаёт reader, читающий переменные из {@link System#getenv()}.
     */
    public EnvironmentConfigReader() { this(System.getenv()); }

    /**
     * Создаёт reader с заданным источником переменных.
     *
     * @param envSource карта с переменными окружения
     */
    public EnvironmentConfigReader(Map<String, String> envSource) {
        this.envSource = Map.copyOf(envSource);
        this.objectMapper = JsonMapper.builder()
                .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS, true)
                .build();
    }

    @Override
    public AppConfig read() throws ConfigurationException {
        DatabaseConfig database = new DatabaseConfig(
                require(DB_URL), require(DB_USER), require(DB_PASSWORD));
        Map<HeroRarity, RarityConfig> rarityConfigs = Map.of(
                HeroRarity.COMMON, new RarityConfig(1, 5, 10, 200),
                HeroRarity.RARE, new RarityConfig(3, 15, 50, 1000),
                HeroRarity.EPIC, new RarityConfig(8, 40, 200, 5000),
                HeroRarity.LEGENDARY, new RarityConfig(20, 100, 1000, 25000)
        );
        GameConfig game;
        try {
            game = new GameConfig(
                    Duration.ofMinutes(readPositiveLong(DAILY_COOLDOWN_MINUTES, DEFAULT_DAILY_COOLDOWN_MINUTES)),
                    Duration.ofMinutes(readPositiveLong(NOTIFICATION_INTERVAL_MINUTES,
                            DEFAULT_NOTIFICATION_INTERVAL_MINUTES)),
                    readNonBlank(CURRENCY_NAME, DEFAULT_CURRENCY_NAME),
                    readNonBlank(CURRENCY_EMOJI, DEFAULT_CURRENCY_EMOJI),
                    readNonBlank(SHARDS_EMOJI, DEFAULT_SHARDS_EMOJI),
                    rarityConfigs,
                    readMarketCommission(),
                    readBattleConfig(),
                    readPromoConfig(),
                    Duration.ofMinutes(readPositiveLong(
                            DIALOG_TTL_MINUTES, DEFAULT_DIALOG_TTL_MINUTES)));
        } catch (IllegalArgumentException exception) {
            throw new InvalidConfigurationException("GAME_CONFIG", exception.getMessage(), exception);
        }
        return new AppConfig(
                require(BOT_TOKEN), readOptional(DISCORD_TOKEN), database, game, readAdminIds());
    }

    /**
     * Читает комиссию рынка.
     * <p>
     * Диапазон допустимых значений проверяет конструктор {@link MarketCommission}.
     *
     * @return комиссия рынка
     * @throws ConfigurationException если значение некорректно
     */
    private MarketCommission readMarketCommission() throws ConfigurationException {
        int percent = readInt(MARKET_COMMISSION_PERCENT, DEFAULT_MARKET_COMMISSION_PERCENT);
        try {
            return new MarketCommission(percent);
        } catch (IllegalArgumentException exception) {
            throw new InvalidConfigurationException(MARKET_COMMISSION_PERCENT,
                    exception.getMessage(), exception);
        }
    }

    /**
     * Читает настройки боёв.
     *
     * @return настройки боёв
     * @throws ConfigurationException если значение переменной некорректно
     */
    private BattleConfig readBattleConfig() throws ConfigurationException {
        BattleConfig defaults = BattleConfig.defaults();
        try {
            return new BattleConfig(
                    readInt(PVP_ATTACK_WIN_GEMS, defaults.pvpAttackWinGems()),
                    readInt(PVP_ATTACK_LOSS_GEMS, defaults.pvpAttackLossGems()),
                    readInt(PVP_DEFENSE_WIN_GEMS, defaults.pvpDefenseWinGems()),
                    readInt(BATTLE_INITIAL_RATING, defaults.initialRating()),
                    readInt(PVP_WIN_RATING, defaults.pvpWinRating()),
                    readInt(PVP_LOSS_RATING, defaults.pvpLossRating()),
                    readInt(PVP_DEFENSE_WIN_RATING, defaults.pvpDefenseWinRating()),
                    readInt(DAILY_PVP_REWARD_LIMIT, defaults.dailyPvpRewardLimit()),
                    readInt(DAILY_BOT_REWARD_LIMIT, defaults.dailyBotRewardLimit()),
                    readInt(BATTLE_DAY_START_HOUR, defaults.dayStartHour()),
                    readInt(BATTLE_CRIT_CHANCE_PERCENT, defaults.critChancePercent()),
                    readBattleCritMultiplier(defaults.critMultiplier()),
                    readBotLevels(defaults.botLevels()),
                    readInt(BATTLE_COOLDOWN_SECONDS, defaults.battleCooldownSeconds()),
                    readInt(BATTLE_ANTI_FARM_SECONDS, defaults.antiFarmCooldownSeconds()));
        } catch (IllegalArgumentException exception) {
            throw new InvalidConfigurationException("BATTLE_CONFIG", exception.getMessage(), exception);
        }
    }

    /**
     * Читает настройки промокодов.
     *
     * @return настройки промокодов
     * @throws ConfigurationException если значение переменной некорректно
     */
    private PromoConfig readPromoConfig() throws ConfigurationException {
        PromoConfig defaults = PromoConfig.defaults();
        try {
            return new PromoConfig(readInt(PROMO_MAX_REWARDS, defaults.maxRewards()));
        } catch (IllegalArgumentException exception) {
            throw new InvalidConfigurationException(PROMO_MAX_REWARDS, exception.getMessage(), exception);
        }
    }

    /**
     * Читает список администраторов из CSV.
     *
     * @return множество идентификаторов администраторов
     * @throws InvalidConfigurationException если идентификатор не является положительным числом
     */
    private Set<Long> readAdminIds() throws InvalidConfigurationException {
        String value = envSource.get(ADMIN_IDS);
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        Set<Long> adminIds = new HashSet<>();
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            long adminId;
            try {
                adminId = Long.parseLong(trimmed);
            } catch (NumberFormatException exception) {
                throw new InvalidConfigurationException(ADMIN_IDS,
                        "Invalid admin id: " + trimmed, exception);
            }
            if (adminId <= 0) {
                throw new InvalidConfigurationException(ADMIN_IDS,
                        "Admin id must be positive: " + adminId);
            }
            adminIds.add(adminId);
        }
        return Set.copyOf(adminIds);
    }

    /**
     * Читает JSON-описание уровней ботов.
     * <p>
     * Ожидается JSON-массив объектов с полями {@code name}, {@code minRarity},
     * {@code maxRarity}, {@code winGems} и {@code lossGems}. Редкости задаются
     * именами констант {@link HeroRarity}.
     *
     * @param defaults уровни ботов по умолчанию
     * @return уровни ботов
     * @throws InvalidConfigurationException если JSON некорректен
     */
    private List<BotLevelConfig> readBotLevels(List<BotLevelConfig> defaults)
            throws InvalidConfigurationException {
        String value = envSource.get(BOT_LEVELS);
        if (value == null || value.isBlank()) {
            return defaults;
        }
        try {
            return objectMapper.readValue(value, new TypeReference<>() { });
        } catch (JsonProcessingException exception) {
            throw new InvalidConfigurationException(BOT_LEVELS,
                    "Invalid bot levels JSON: " + BOT_LEVELS, exception);
        }
    }

    /**
     * Возвращает значение обязательной переменной окружения.
     *
     * @param name имя переменной
     * @return непустое значение переменной
     * @throws MissingEnvironmentVariableException если переменная отсутствует или содержит только пробелы
     */
    private String require(String name) throws MissingEnvironmentVariableException {
        String value = envSource.get(name);
        if (value == null || value.isBlank()) throw new MissingEnvironmentVariableException(name);
        return value;
    }

    /**
     * Читает необязательную переменную окружения.
     *
     * @param name имя переменной
     * @return значение переменной или {@code null}, если переменная не задана
     *         либо содержит только пробелы
     */
    private String readOptional(String name) {
        String value = envSource.get(name);
        return value == null || value.isBlank() ? null : value.trim();
    }

    /**
     * Читает непустое строковое значение из переменной окружения.
     * <p>
     * Если переменная не задана или содержит только пробелы, возвращает значение по умолчанию.
     *
     * @param name         имя переменной
     * @param defaultValue значение по умолчанию
     * @return непустое значение переменной или значение по умолчанию
     */
    private String readNonBlank(String name, String defaultValue) {
        String value = envSource.get(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    /**
     * Читает числовое значение из переменной окружения, проверяя его на положительность
     * и максимально допустимый предел.
     * <p>
     * Если переменная не задана или пуста, возвращает переданное значение по умолчанию.
     *
     * @param name         имя переменной
     * @param defaultValue значение по умолчанию (используется, если переменная не задана)
     * @return валидное положительное число
     * @throws InvalidConfigurationException если значение не является числом,
     *                                       меньше или равно нулю, либо слишком велико
     */
    private long readPositiveLong(String name, long defaultValue) throws InvalidConfigurationException {
        String value = envSource.get(name);
        if (value == null || value.isBlank()) return defaultValue;
        try {
            long parsed = Long.parseLong(value.trim());
            if (parsed <= 0) {
                throw new InvalidConfigurationException(name,
                        "Configuration parameter " + name + " must be positive, got: " + parsed);
            }
            if (parsed > MAX_DURATION_MINUTES) {
                throw new InvalidConfigurationException(name,
                        "Configuration parameter " + name + " is too large: " + parsed);
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new InvalidConfigurationException(name,
                    "Invalid numeric configuration: " + name, exception);
        }
    }

    /**
     * Читает целое число из переменной окружения.
     *
     * @param name         имя переменной
     * @param defaultValue значение по умолчанию
     * @return целое число
     * @throws InvalidConfigurationException если значение не является целым числом
     */
    private int readInt(String name, int defaultValue) throws InvalidConfigurationException {
        String value = envSource.get(name);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new InvalidConfigurationException(name,
                    "Invalid numeric configuration: " + name, exception);
        }
    }

    /**
     * Читает множитель критического удара из переменной окружения.
     *
     * @param defaultValue значение по умолчанию
     * @return множитель критического удара
     * @throws InvalidConfigurationException если значение не является числом
     */
    private double readBattleCritMultiplier(double defaultValue) throws InvalidConfigurationException {
        String value = envSource.get(BATTLE_CRIT_MULTIPLIER);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            throw new InvalidConfigurationException(BATTLE_CRIT_MULTIPLIER,
                    "Invalid numeric configuration: " + BATTLE_CRIT_MULTIPLIER, exception);
        }
    }
}
