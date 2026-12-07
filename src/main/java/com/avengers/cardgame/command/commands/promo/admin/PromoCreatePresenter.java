package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.exception.PromoDraftNotFoundException;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.presentation.PromoRewardRenderer;
import com.avengers.cardgame.service.PromoDraftService;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Формирует сообщения мастера создания промокода.
 */
public final class PromoCreatePresenter {

    private static final String CODE_PROMPT =
            "Введите код промокода (4-32 символа: A-Z, 0-9, _).";
    private static final String LIMIT_PROMPT =
            "Введите лимит активаций (0 — без ограничения).";
    private static final String EXPIRY_PROMPT =
            "Введите дату окончания в формате YYYY-MM-DD или «-» для бессрочного.";
    private static final String REWARD_PROMPT = """
            Добавьте награду одним из способов:
            gems:<количество>
            shards:<количество>
            hero:<id героя>
            rarity:<COMMON|RARE|EPIC|LEGENDARY>
            Когда закончите, нажмите «Готово».""";

    private final PromoDraftService promoDraftService;
    private final PromoRewardRenderer rewardRenderer;

    /**
     * @param promoDraftService сервис черновиков
     * @param rewardRenderer    рендерер наград
     */
    public PromoCreatePresenter(
            PromoDraftService promoDraftService,
            PromoRewardRenderer rewardRenderer
    ) {
        this.promoDraftService = Objects.requireNonNull(promoDraftService,
                "Promo draft service must not be null");
        this.rewardRenderer = Objects.requireNonNull(rewardRenderer,
                "Reward renderer must not be null");
    }

    /**
     * Формирует сообщение для текущего шага.
     *
     * @param state   состояние
     * @param adminId идентификатор администратора
     * @param runtime контекст выполнения
     * @return сообщение
     */
    public Message prompt(PromoCreateState state, long adminId, CommandRuntime runtime) {
        String text = switch (state) {
            case AWAIT_CODE -> CODE_PROMPT;
            case AWAIT_LIMIT -> LIMIT_PROMPT;
            case AWAIT_EXPIRY -> EXPIRY_PROMPT;
            case AWAIT_REWARD -> rewardPrompt(adminId);
            case CONFIRM -> confirmationText(adminId);
        };
        return new Message(text, buttons(state, runtime));
    }

    private List<List<Button>> buttons(PromoCreateState state, CommandRuntime runtime) {
        return switch (state) {
            case AWAIT_CODE -> List.of(List.of(cancelButton(runtime)));
            case AWAIT_LIMIT, AWAIT_EXPIRY -> List.of(List.of(
                    backButton(runtime), cancelButton(runtime)));
            case AWAIT_REWARD -> List.of(
                    List.of(finishButton(runtime), backButton(runtime)),
                    List.of(cancelButton(runtime)));
            case CONFIRM -> List.of(
                    List.of(confirmButton(runtime), backButton(runtime)),
                    List.of(cancelButton(runtime)));
        };
    }

    private Button finishButton(CommandRuntime runtime) {
        return new Button("✅ Готово", runtime.callbacks().callback("finish"));
    }

    private Button confirmButton(CommandRuntime runtime) {
        return new Button("✅ Создать", runtime.callbacks().callback("confirm"));
    }

    private Button backButton(CommandRuntime runtime) {
        return new Button("↩️ Назад", runtime.callbacks().callback("back"));
    }

    private Button cancelButton(CommandRuntime runtime) {
        return new Button("❌ Отмена", runtime.callbacks().callback("cancel"));
    }

    private String rewardPrompt(long adminId) {
        List<PromoReward> rewards = currentRewards(adminId);
        if (rewards.isEmpty()) {
            return REWARD_PROMPT;
        }
        String added = rewards.stream()
                .map(rewardRenderer::render)
                .collect(Collectors.joining("\n"));
        return REWARD_PROMPT + "\n\nУже добавлено:\n" + added;
    }

    private String confirmationText(long adminId) {
        PromoDraft draft;
        try {
            draft = promoDraftService.get(adminId);
        } catch (PromoDraftNotFoundException exception) {
            return "Черновик не найден. Начните заново.";
        }
        if (!(draft instanceof PromoDraft.Confirmation confirmation)) {
            return "Черновик ещё не готов. Нажмите «Готово», чтобы завершить награды.";
        }
        String rewards = confirmation.rewards().toList().stream()
                .map(rewardRenderer::render)
                .collect(Collectors.joining("\n"));
        return """
                Проверьте промокод:
                Код: %s
                Лимит: %s
                Срок: %s
                Награды:
                %s

                Создать промокод?""".formatted(
                confirmation.code(),
                formatLimit(confirmation.activationLimit()),
                formatExpiry(confirmation.expiresOn()),
                rewards);
    }

    private List<PromoReward> currentRewards(long adminId) {
        try {
            PromoDraft draft = promoDraftService.get(adminId);
            return switch (draft) {
                case PromoDraft.ExpirationSelection selection -> selection.rewards();
                case PromoDraft.RewardsSelection selection -> selection.rewards().toList();
                case PromoDraft.Confirmation selection -> selection.rewards().toList();
                default -> List.of();
            };
        } catch (PromoDraftNotFoundException exception) {
            return List.of();
        }
    }

    private String formatLimit(int limit) {
        return limit == 0 ? "без ограничения" : Integer.toString(limit);
    }

    private String formatExpiry(LocalDate expiresOn) {
        return expiresOn == null ? "бессрочно" : expiresOn.toString();
    }
}
