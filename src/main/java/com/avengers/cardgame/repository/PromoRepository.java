package com.avengers.cardgame.repository;

import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoReward;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий промокодов и их активаций.
 */
public interface PromoRepository {

    /**
     * Находит промокод по коду.
     *
     * @param code код в верхнем регистре
     * @return промокод, если найден
     */
    @NotNull Optional<PromoCode> findByCode(@NotNull String code);

    /**
     * Проверяет существование промокода по коду.
     *
     * @param code код в верхнем регистре
     * @return {@code true}, если промокод существует
     */
    boolean existsByCode(@NotNull String code);

    /**
     * Сохраняет новый промокод.
     *
     * @param promoCode промокод без присвоенного идентификатора
     * @return сохранённый промокод
     * @throws PromoCodeAlreadyExistsException если код уже занят
     */
    @NotNull PromoCode create(@NotNull PromoCode promoCode) throws PromoCodeAlreadyExistsException;

    /**
     * Возвращает все промокоды.
     *
     * @return промокоды с числом активаций
     */
    @NotNull List<PromoCode> findAll();

    /**
     * Включает или отключает промокод.
     *
     * @param promoCodeId идентификатор промокода
     * @param active      новое состояние
     * @throws PromoCodeNotFoundException если промокод не найден
     */
    void setActive(long promoCodeId, boolean active) throws PromoCodeNotFoundException;

    /**
     * Активирует промокод и выдаёт награды.
     * <p>
     * Проверяет доступность промокода и отсутствие повторной активации,
     * блокирует промокод, увеличивает счётчик, сохраняет фактически
     * выданные награды и начисляет их игроку в одной транзакции.
     * Если выдать хотя бы одну награду не удалось, не сохраняется ничего.
     *
     * @param promoCodeId    идентификатор промокода
     * @param userId         идентификатор игрока
     * @param grantedRewards фактически выданные награды
     * @param activatedAt    момент активации
     * @return результат активации с обновлёнными балансами
     * @throws PromoCodeNotFoundException     если промокод не найден
     * @throws PromoCodeUnavailableException  если промокод отключён, истёк или исчерпан
     * @throws PromoAlreadyActivatedException если игрок уже активировал этот промокод
     * @throws InvalidPromoException          если награды не удалось выдать
     * @throws UserNotFoundException          если игрок не найден
     */
    @NotNull PromoActivationResult activate(
            long promoCodeId,
            long userId,
            @NotNull List<PromoReward> grantedRewards,
            @NotNull LocalDateTime activatedAt)
            throws PromoCodeNotFoundException, PromoCodeUnavailableException,
            PromoAlreadyActivatedException, InvalidPromoException, UserNotFoundException;
}
