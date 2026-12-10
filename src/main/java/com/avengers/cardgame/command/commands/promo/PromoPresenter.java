package com.avengers.cardgame.command.commands.promo;

import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.presentation.PromoRewardRenderer;

import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Формирует сообщения сценария активации промокода.
 */
public final class PromoPresenter {

    /** Текст приглашения ко вводу кода. */
    private static final String PROMPT_TEXT = "🎟 Введите код промокода.";

    /** Эмодзи валюты. */
    private final String currencyEmoji;

    /** Эмодзи кусочков. */
    private final String shardsEmoji;

    /** Рендерер наград. */
    private final PromoRewardRenderer rewardRenderer;

    /**
     * @param currencyEmoji  эмодзи валюты
     * @param shardsEmoji    эмодзи кусочков
     * @param rewardRenderer рендерер наград
     */
    public PromoPresenter(
            String currencyEmoji,
            String shardsEmoji,
            PromoRewardRenderer rewardRenderer
    ) {
        this.currencyEmoji = Objects.requireNonNull(currencyEmoji,
                "Currency emoji must not be null");
        this.shardsEmoji = Objects.requireNonNull(shardsEmoji,
                "Shards emoji must not be null");
        this.rewardRenderer = Objects.requireNonNull(rewardRenderer,
                "Reward renderer must not be null");
    }

    /**
     * Возвращает приглашение ко вводу кода.
     *
     * @return сообщение
     */
    public Message prompt() {
        return new Message(PROMPT_TEXT);
    }

    /**
     * Формирует сообщение об успешной активации.
     *
     * @param result результат активации
     * @return сообщение
     */
    public Message activated(PromoActivationResult result) {
        String rewards = result.grantedRewards().stream()
                .map(rewardRenderer::render)
                .collect(Collectors.joining("\n"));
        return new Message("""
                🎁 Промокод %s активирован!
                %s

                Баланс: %d %s
                Кусочки: %d %s""".formatted(
                result.code(),
                rewards,
                result.balance(),
                currencyEmoji,
                result.shards(),
                shardsEmoji));
    }

    /**
     * Формирует сообщение об ошибке.
     *
     * @param text текст ошибки
     * @return сообщение
     */
    public Message error(String text) {
        return new Message(text);
    }

    /**
     * Формирует сообщение о недоступном промокоде.
     *
     * @param reason причина
     * @return сообщение
     */
    public Message unavailable(PromoCodeUnavailableException.Reason reason) {
        return new Message(switch (reason) {
            case INACTIVE -> "Промокод отключён.";
            case EXPIRED -> "Срок действия промокода истёк.";
            case EXHAUSTED -> "Лимит активаций промокода исчерпан.";
        });
    }
}
