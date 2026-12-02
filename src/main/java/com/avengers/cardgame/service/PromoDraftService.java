package com.avengers.cardgame.service;

import com.avengers.cardgame.exception.InvalidPromoDraftStageException;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoDraftNotFoundException;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoReward;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;

/**
 * Сервис пошагового мастера создания промокода.
 * <p>
 * Черновик хранится в памяти, по одному на администратора, и теряется
 * при перезапуске. Каждый метод возвращает актуальное состояние
 * черновика для отображения следующего шага.
 */
public interface PromoDraftService {

    /**
     * Начинает новый черновик и заменяет предыдущий черновик администратора.
     *
     * @param adminId идентификатор администратора
     * @param code    код промокода
     * @return черновик на шаге выбора лимита
     * @throws InvalidPromoException           если код некорректен
     * @throws PromoCodeAlreadyExistsException если код уже существует
     */
    @NotNull PromoDraft start(long adminId, @NotNull String code)
            throws InvalidPromoException, PromoCodeAlreadyExistsException;

    /**
     * Возвращает текущий черновик администратора.
     *
     * @param adminId идентификатор администратора
     * @return черновик
     * @throws PromoDraftNotFoundException если черновика нет
     */
    @NotNull PromoDraft get(long adminId) throws PromoDraftNotFoundException;

    /**
     * Задаёт лимит активаций и переходит к выбору срока.
     *
     * @param adminId идентификатор администратора
     * @param limit   лимит активаций; {@code 0} — без ограничения
     * @return черновик на шаге выбора срока
     * @throws InvalidPromoDraftStageException если шаг не тот
     * @throws InvalidPromoException           если лимит некорректен
     * @throws PromoDraftNotFoundException     если черновика нет
     */
    @NotNull PromoDraft setLimit(long adminId, int limit)
            throws InvalidPromoDraftStageException, InvalidPromoException, PromoDraftNotFoundException;

    /**
     * Задаёт срок действия и переходит к добавлению наград.
     *
     * @param adminId   идентификатор администратора
     * @param expiresOn дата окончания; {@code null} — бессрочно
     * @return черновик на шаге наград
     * @throws InvalidPromoDraftStageException если шаг не тот
     * @throws PromoDraftNotFoundException     если черновика нет
     */
    @NotNull PromoDraft setExpiry(long adminId, @Nullable LocalDate expiresOn)
            throws InvalidPromoDraftStageException, PromoDraftNotFoundException;

    /**
     * Добавляет награду в черновик.
     *
     * @param adminId идентификатор администратора
     * @param reward  добавляемая награда
     * @return черновик с новой наградой
     * @throws InvalidPromoDraftStageException если шаг не тот
     * @throws InvalidPromoException           если награда некорректна или превышен максимум наград
     * @throws PromoDraftNotFoundException     если черновика нет
     */
    @NotNull PromoDraft addReward(long adminId, @NotNull PromoReward reward)
            throws InvalidPromoDraftStageException, InvalidPromoException, PromoDraftNotFoundException;

    /**
     * Завершает добавление наград и переходит к подтверждению.
     *
     * @param adminId идентификатор администратора
     * @return черновик на шаге подтверждения
     * @throws InvalidPromoDraftStageException если шаг не тот
     * @throws InvalidPromoException           если не добавлено ни одной награды
     * @throws PromoDraftNotFoundException     если черновика нет
     */
    @NotNull PromoDraft finish(long adminId)
            throws InvalidPromoDraftStageException, InvalidPromoException, PromoDraftNotFoundException;

    /**
     * Возвращает черновик на предыдущий шаг.
     *
     * @param adminId идентификатор администратора
     * @return черновик на предыдущем шаге
     * @throws InvalidPromoDraftStageException если шаг не позволяет вернуться назад
     * @throws PromoDraftNotFoundException     если черновика нет
     */
    @NotNull PromoDraft back(long adminId)
            throws InvalidPromoDraftStageException, PromoDraftNotFoundException;

    /**
     * Создаёт промокод из подтверждённого черновика и удаляет черновик.
     *
     * @param adminId идентификатор администратора
     * @return созданный промокод
     * @throws InvalidPromoDraftStageException если шаг не тот
     * @throws InvalidPromoException           если данные черновика некорректны
     * @throws PromoCodeAlreadyExistsException если код уже существует
     * @throws PromoDraftNotFoundException     если черновика нет
     */
    @NotNull PromoCode confirm(long adminId)
            throws InvalidPromoDraftStageException, InvalidPromoException,
            PromoCodeAlreadyExistsException, PromoDraftNotFoundException;

    /**
     * Удаляет черновик администратора.
     * <p>
     * Если черновика нет, метод ничего не делает.
     *
     * @param adminId идентификатор администратора
     */
    void cancel(long adminId);
}
