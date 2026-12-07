package com.avengers.cardgame.config;

import com.avengers.cardgame.model.HeroRarity;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * Игровые настройки (кулдауны, интервалы, параметры валюты и экономики).
 *
 * @param dailyCooldown           время ожидания между командами /daily
 * @param notificationInterval    интервал проверки планировщика уведомлений
 * @param currencyName            название игровой валюты
 * @param currencyEmoji           эмодзи игровой валюты
 * @param shardsEmoji             эмодзи игровых кусочков
 * @param rarityConfigs     экономические параметры редкостей
 * @param marketCommission  комиссия рынка
 * @param battle            настройки боёв, рейтинга и ботов
 * @param promo             настройки промокодов
 * @param dialogTtl         время жизни неактивной диалоговой сессии
 */
public record GameConfig(
        Duration dailyCooldown,
        Duration notificationInterval,
        @NotNull String currencyName,
        @NotNull String currencyEmoji,
        @NotNull String shardsEmoji,
        @NotNull Map<HeroRarity, RarityConfig> rarityConfigs,
        @NotNull MarketCommission marketCommission,
        @NotNull BattleConfig battle,
        @NotNull PromoConfig promo,
        Duration dialogTtl
) {

    /** Время жизни диалоговой сессии по умолчанию (30 минут). */
    private static final Duration DEFAULT_DIALOG_TTL = Duration.ofMinutes(30);

    /**
     * Создаёт конфигурацию с валидацией инвариантов.
     *
     * @param dailyCooldown           время ожидания между /daily
     * @param notificationInterval    интервал планировщика
     * @param currencyName            название валюты
     * @param currencyEmoji           эмодзи валюты
     * @param shardsEmoji             эмодзи кусочков
     * @param rarityConfigs           экономические параметры редкостей
     * @param marketCommission        комиссия рынка
     * @param battle                  настройки боёв, рейтинга и ботов
     * @param promo                   настройки промокодов
     * @param dialogTtl               время жизни неактивной диалоговой сессии
     * @throws IllegalArgumentException если длительности отрицательные или нулевые,
     *                                  название или эмодзи пустые, не заданы параметры
     *                                  какой-либо редкости
     */
    public GameConfig {
        if (dailyCooldown == null || dailyCooldown.isNegative() || dailyCooldown.isZero()) {
            throw new IllegalArgumentException("Daily cooldown must be positive");
        }
        if (notificationInterval == null || notificationInterval.isNegative() || notificationInterval.isZero()) {
            throw new IllegalArgumentException("Notification interval must be positive");
        }
        Objects.requireNonNull(currencyName, "Currency name must not be null");
        Objects.requireNonNull(currencyEmoji, "Currency emoji must not be null");
        Objects.requireNonNull(shardsEmoji, "Shards emoji must not be null");
        if (currencyName.isBlank()) {
            throw new IllegalArgumentException("Currency name must not be blank");
        }
        if (currencyEmoji.isBlank()) {
            throw new IllegalArgumentException("Currency emoji must not be blank");
        }
        if (shardsEmoji.isBlank()) {
            throw new IllegalArgumentException("Shards emoji must not be blank");
        }
        Objects.requireNonNull(rarityConfigs, "Rarity configs must not be null");
        for (HeroRarity rarity : HeroRarity.values()) {
            if (!rarityConfigs.containsKey(rarity)) {
                throw new IllegalArgumentException("Missing rarity config for " + rarity);
            }
        }
        Objects.requireNonNull(marketCommission, "Market commission must not be null");
        Objects.requireNonNull(battle, "Battle config must not be null");
        Objects.requireNonNull(promo, "Promo config must not be null");
        if (dialogTtl == null || dialogTtl.isNegative() || dialogTtl.isZero()) {
            throw new IllegalArgumentException("Dialog TTL must be positive");
        }
    }

    /**
     * Создаёт конфигурацию с настройками боёв и промокодов по умолчанию.
     * <p>
     * Перегрузка сохраняет совместимость с кодом, который ещё не знает
     * о новых разделах конфигурации.
     *
     * @param dailyCooldown           время ожидания между /daily
     * @param notificationInterval    интервал планировщика
     * @param currencyName            название валюты
     * @param currencyEmoji           эмодзи валюты
     * @param shardsEmoji             эмодзи кусочков
     * @param rarityConfigs           экономические параметры редкостей
     * @param marketCommission        комиссия рынка
     */
    public GameConfig(
            Duration dailyCooldown,
            Duration notificationInterval,
            @NotNull String currencyName,
            @NotNull String currencyEmoji,
            @NotNull String shardsEmoji,
            @NotNull Map<HeroRarity, RarityConfig> rarityConfigs,
            @NotNull MarketCommission marketCommission
    ) {
        this(dailyCooldown, notificationInterval, currencyName, currencyEmoji, shardsEmoji,
                rarityConfigs, marketCommission, BattleConfig.defaults(), PromoConfig.defaults(),
                DEFAULT_DIALOG_TTL);
    }

    /**
     * Создаёт конфигурацию с TTL диалоговой сессии по умолчанию.
     *
     * @param dailyCooldown           время ожидания между /daily
     * @param notificationInterval    интервал планировщика
     * @param currencyName            название валюты
     * @param currencyEmoji           эмодзи валюты
     * @param shardsEmoji             эмодзи кусочков
     * @param rarityConfigs           экономические параметры редкостей
     * @param marketCommission        комиссия рынка
     * @param battle                  настройки боёв, рейтинга и ботов
     * @param promo                   настройки промокодов
     */
    public GameConfig(
            Duration dailyCooldown,
            Duration notificationInterval,
            @NotNull String currencyName,
            @NotNull String currencyEmoji,
            @NotNull String shardsEmoji,
            @NotNull Map<HeroRarity, RarityConfig> rarityConfigs,
            @NotNull MarketCommission marketCommission,
            @NotNull BattleConfig battle,
            @NotNull PromoConfig promo
    ) {
        this(dailyCooldown, notificationInterval, currencyName, currencyEmoji, shardsEmoji,
                rarityConfigs, marketCommission, battle, promo, DEFAULT_DIALOG_TTL);
    }

    /**
     * Возвращает экономические параметры редкости.
     *
     * @param rarity редкость
     * @return параметры редкости
     * @throws IllegalStateException если параметры редкости отсутствуют
     */
    public @NotNull RarityConfig rarity(@NotNull HeroRarity rarity) {
        RarityConfig config = rarityConfigs.get(rarity);
        if (config == null) {
            throw new IllegalStateException("Missing rarity config for " + rarity);
        }
        return config;
    }
}
