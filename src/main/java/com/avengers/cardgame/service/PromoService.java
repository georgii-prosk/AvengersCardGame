package com.avengers.cardgame.service;

import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Сервис промокодов: активация, создание и управление доступностью.
 */
public interface PromoService {

    /**
     * Активирует промокод для игрока.
     * <p>
     * Проверяет код, доступность промокода и повторную активацию.
     * Случайные награды разрешаются в конкретных героев до транзакции.
     * Награды выдаются по принципу «всё или ничего».
     *
     * @param userId идентификатор игрока
     * @param code   введённый код
     * @return результат активации с фактически выданными наградами
     * @throws InvalidPromoException         если код некорректен или награды не удалось выдать
     * @throws PromoCodeNotFoundException    если промокод не найден
     * @throws PromoCodeUnavailableException если промокод отключён, истёк или исчерпан
     * @throws PromoAlreadyActivatedException если игрок уже активировал этот промокод
     * @throws UserNotFoundException          если игрок не найден
     */
    @NotNull PromoActivationResult activate(long userId, @NotNull String code)
            throws InvalidPromoException, PromoCodeNotFoundException,
            PromoCodeUnavailableException, PromoAlreadyActivatedException, UserNotFoundException;

    /**
     * Создаёт промокод из подтверждённого черновика.
     *
     * @param draft черновик на шаге подтверждения
     * @return созданный промокод
     * @throws InvalidPromoException          если данные черновика некорректны
     * @throws PromoCodeAlreadyExistsException если код уже существует
     */
    @NotNull PromoCode create(@NotNull PromoDraft draft)
            throws InvalidPromoException, PromoCodeAlreadyExistsException;

    /**
     * Возвращает все промокоды для админского списка.
     *
     * @return промокоды с числом активаций
     */
    @NotNull List<PromoCode> list();

    /**
     * Включает или отключает промокод.
     *
     * @param code   код промокода
     * @param active новое состояние
     * @throws PromoCodeNotFoundException если промокод не найден
     */
    void setActive(@NotNull String code, boolean active) throws PromoCodeNotFoundException;

    /**
     * Проверяет существование промокода с указанным кодом.
     *
     * @param code код промокода
     * @return {@code true}, если промокод уже существует
     */
    boolean exists(@NotNull String code);
}
