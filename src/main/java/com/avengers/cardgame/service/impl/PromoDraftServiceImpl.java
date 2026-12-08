package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.config.PromoConfig;
import com.avengers.cardgame.exception.InvalidPromoDraftStageException;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoDraftNotFoundException;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoDraftStage;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.service.PromoDraftService;
import com.avengers.cardgame.service.PromoService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

/**
 * Реализация {@link PromoDraftService} с хранением черновиков в памяти.
 * <p>
 * Черновики живут до перезапуска приложения и хранятся отдельно для каждого
 * администратора.
 */
public class PromoDraftServiceImpl implements PromoDraftService {

    /** Количество полос блокировок для операций над черновиками. */
    private static final int LOCK_STRIPES = 64;

    /** Допустимый формат кода промокода. */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_]{4,32}$");

    /** Сервис промокодов. */
    private final PromoService promoService;

    /** Настройки промокодов. */
    private final PromoConfig promoConfig;

    /** Черновики по идентификатору администратора. */
    private final ConcurrentMap<Long, PromoDraft> drafts = new ConcurrentHashMap<>();

    /** Полосы блокировок для изменения черновиков. */
    private final Object[] locks = new Object[LOCK_STRIPES];

    /**
     * @param promoService сервис промокодов
     * @param promoConfig  настройки промокодов
     */
    public PromoDraftServiceImpl(PromoService promoService, PromoConfig promoConfig) {
        this.promoService = Objects.requireNonNull(promoService, "Promo service must not be null");
        this.promoConfig = Objects.requireNonNull(promoConfig, "Promo config must not be null");
        for (int index = 0; index < locks.length; index++) {
            locks[index] = new Object();
        }
    }

    @Override
    public @NotNull PromoDraft start(long adminId, @NotNull String code)
            throws InvalidPromoException, PromoCodeAlreadyExistsException {
        String normalizedCode = normalizeCode(code);
        synchronized (lockFor(adminId)) {
            if (promoService.exists(normalizedCode)) {
                throw new PromoCodeAlreadyExistsException(normalizedCode);
            }
            PromoDraft draft = new PromoDraft.NameSelection(adminId, normalizedCode);
            drafts.put(adminId, draft);
            return draft;
        }
    }

    @Override
    public @NotNull PromoDraft get(long adminId) throws PromoDraftNotFoundException {
        return requireDraft(adminId);
    }

    @Override
    public @NotNull PromoDraft setLimit(long adminId, int limit)
            throws InvalidPromoDraftStageException, InvalidPromoException,
            PromoDraftNotFoundException {
        synchronized (lockFor(adminId)) {
            PromoDraft.NameSelection draft = requireNameSelection(adminId);
            if (limit < 0) {
                throw new InvalidPromoException("Activation limit must be non-negative");
            }
            return save(draft.limit(limit));
        }
    }

    @Override
    public @NotNull PromoDraft setExpiry(long adminId, @Nullable LocalDate expiresOn)
            throws InvalidPromoDraftStageException, PromoDraftNotFoundException {
        synchronized (lockFor(adminId)) {
            PromoDraft.LimitSelection draft = requireLimitSelection(adminId);
            return save(draft.expiration(expiresOn));
        }
    }

    @Override
    public @NotNull PromoDraft addReward(long adminId, @NotNull PromoReward reward)
            throws InvalidPromoDraftStageException, InvalidPromoException,
            PromoDraftNotFoundException {
        Objects.requireNonNull(reward, "Reward must not be null");
        synchronized (lockFor(adminId)) {
            PromoDraft draft = requireDraft(adminId);
            if (draft instanceof PromoDraft.ExpirationSelection expiration) {
                ensureRewardLimit(expiration.rewards().size());
                return save(expiration.reward(reward));
            }
            if (draft instanceof PromoDraft.RewardsSelection rewards) {
                ensureRewardLimit(rewards.rewards().values().size());
                return save(rewards.add(reward));
            }
            throw stageException(PromoDraftStage.REWARDS, stageOf(draft));
        }
    }

    @Override
    public @NotNull PromoDraft finish(long adminId)
            throws InvalidPromoDraftStageException, InvalidPromoException,
            PromoDraftNotFoundException {
        synchronized (lockFor(adminId)) {
            PromoDraft draft = requireDraft(adminId);
            if (draft instanceof PromoDraft.RewardsSelection rewards) {
                return save(rewards.finish());
            }
            if (draft instanceof PromoDraft.ExpirationSelection) {
                throw new InvalidPromoException(
                        "Promo code must contain at least one reward");
            }
            throw stageException(PromoDraftStage.REWARDS, stageOf(draft));
        }
    }

    @Override
    public @NotNull PromoDraft back(long adminId)
            throws InvalidPromoDraftStageException, PromoDraftNotFoundException {
        synchronized (lockFor(adminId)) {
            PromoDraft draft = requireDraft(adminId);
            PromoDraft previous = switch (draft) {
                case PromoDraft.LimitSelection selection -> selection.back();
                case PromoDraft.ExpirationSelection selection -> selection.back();
                case PromoDraft.RewardsSelection selection -> selection.back();
                case PromoDraft.Confirmation selection -> selection.back();
                case PromoDraft.NameSelection ignored -> throw stageException(
                        PromoDraftStage.LIMIT, stageOf(draft));
            };
            return save(previous);
        }
    }

    @Override
    public @NotNull PromoCode confirm(long adminId)
            throws InvalidPromoDraftStageException, InvalidPromoException,
            PromoCodeAlreadyExistsException, PromoDraftNotFoundException {
        synchronized (lockFor(adminId)) {
            PromoDraft draft = requireDraft(adminId);
            if (draft instanceof PromoDraft.Confirmation confirmation) {
                PromoCode promoCode = promoService.create(confirmation);
                drafts.remove(adminId);
                return promoCode;
            }
            throw stageException(PromoDraftStage.CONFIRMATION, stageOf(draft));
        }
    }

    @Override
    public void cancel(long adminId) {
        drafts.remove(adminId);
    }

    /**
     * Возвращает черновик администратора.
     *
     * @param adminId идентификатор администратора
     * @return черновик
     * @throws PromoDraftNotFoundException если черновика нет
     */
    private PromoDraft requireDraft(long adminId) throws PromoDraftNotFoundException {
        PromoDraft draft = drafts.get(adminId);
        if (draft == null) {
            throw new PromoDraftNotFoundException(adminId);
        }
        return draft;
    }

    /**
     * Возвращает черновик на шаге выбора кода.
     *
     * @param adminId идентификатор администратора
     * @return черновик
     * @throws PromoDraftNotFoundException     если черновика нет
     * @throws InvalidPromoDraftStageException если шаг не совпадает
     */
    private PromoDraft.NameSelection requireNameSelection(long adminId)
            throws PromoDraftNotFoundException, InvalidPromoDraftStageException {
        PromoDraft draft = requireDraft(adminId);
        if (draft instanceof PromoDraft.NameSelection selection) {
            return selection;
        }
        throw stageException(PromoDraftStage.LIMIT, stageOf(draft));
    }

    /**
     * Возвращает черновик на шаге выбора лимита.
     *
     * @param adminId идентификатор администратора
     * @return черновик
     * @throws PromoDraftNotFoundException     если черновика нет
     * @throws InvalidPromoDraftStageException если шаг не совпадает
     */
    private PromoDraft.LimitSelection requireLimitSelection(long adminId)
            throws PromoDraftNotFoundException, InvalidPromoDraftStageException {
        PromoDraft draft = requireDraft(adminId);
        if (draft instanceof PromoDraft.LimitSelection selection) {
            return selection;
        }
        throw stageException(PromoDraftStage.EXPIRY, stageOf(draft));
    }

    /**
     * Проверяет, что количество наград не превышает максимум.
     *
     * @param currentRewards текущее количество наград
     * @throws InvalidPromoException если лимит наград исчерпан
     */
    private void ensureRewardLimit(int currentRewards) throws InvalidPromoException {
        if (currentRewards >= promoConfig.maxRewards()) {
            throw new InvalidPromoException(
                    "Promo code must not contain more than "
                            + promoConfig.maxRewards() + " rewards");
        }
    }

    /**
     * Сохраняет черновик.
     *
     * @param draft черновик
     * @return сохранённый черновик
     */
    private PromoDraft save(PromoDraft draft) {
        drafts.put(draft.adminId(), draft);
        return draft;
    }

    /**
     * Возвращает шаг мастера по типу черновика.
     *
     * @param draft черновик
     * @return текущий шаг
     */
    private static PromoDraftStage stageOf(PromoDraft draft) {
        return switch (draft) {
            case PromoDraft.NameSelection ignored -> PromoDraftStage.LIMIT;
            case PromoDraft.LimitSelection ignored -> PromoDraftStage.EXPIRY;
            case PromoDraft.ExpirationSelection ignored -> PromoDraftStage.REWARDS;
            case PromoDraft.RewardsSelection ignored -> PromoDraftStage.REWARDS;
            case PromoDraft.Confirmation ignored -> PromoDraftStage.CONFIRMATION;
        };
    }

    /**
     * Создаёт ошибку неверного шага.
     *
     * @param expected ожидаемый шаг
     * @param actual   фактический шаг
     * @return доменная ошибка
     */
    private static InvalidPromoDraftStageException stageException(
            PromoDraftStage expected,
            PromoDraftStage actual
    ) {
        return new InvalidPromoDraftStageException(expected, actual);
    }

    /**
     * Нормализует и проверяет код промокода.
     *
     * @param code исходный код
     * @return код в верхнем регистре
     * @throws InvalidPromoException если код не соответствует формату
     */
    private static String normalizeCode(String code) throws InvalidPromoException {
        Objects.requireNonNull(code, "Promo code must not be null");
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!CODE_PATTERN.matcher(normalized).matches()) {
            throw new InvalidPromoException("Invalid promo code: " + code);
        }
        return normalized;
    }

    /**
     * Возвращает блокировку для операций администратора.
     *
     * @param adminId идентификатор администратора
     * @return объект блокировки
     */
    private Object lockFor(long adminId) {
        return locks[Math.floorMod(Long.hashCode(adminId), locks.length)];
    }
}
