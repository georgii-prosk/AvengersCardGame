package com.avengers.cardgame.notification;

import com.avengers.cardgame.bot.Bot;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.presentation.BattleRenderer;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Отправляет защищающемуся уведомление о PvP-бое.
 * <p>
 * Получатель сообщений передаётся через {@link Supplier}, потому что
 * платформенный бот создаётся после сервисов.
 */
public final class BattleNotificationSender implements BattleNotifier {

    private final BattleRenderer renderer;
    private final Supplier<Bot> sender;

    /**
     * @param renderer рендерер отчётов
     * @param sender   поставщик отправителя сообщений
     */
    public BattleNotificationSender(
            @NotNull BattleRenderer renderer,
            @NotNull Supplier<Bot> sender
    ) {
        this.renderer = Objects.requireNonNull(renderer, "Battle renderer must not be null");
        this.sender = Objects.requireNonNull(sender, "Message sender supplier must not be null");
    }

    @Override
    public void notifyDefender(long defenderId, @NotNull BattleReport report) {
        Bot current = sender.get();
        if (current != null) {
            current.sendMessage(renderer.renderDefense(report), defenderId);
        }
    }
}
