package com.avengers.cardgame.scheduler;

import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.notification.DailyNotifier;
import com.avengers.cardgame.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Задача для периодической отправки уведомлений о доступности ежедневной награды.
 */
public class DailyNotificationTask implements Runnable {

    /** Логгер. */
    private final Logger log = LoggerFactory.getLogger(DailyNotificationTask.class);
    /** Репозиторий пользователей. */
    private final UserRepository userRepository;
    /** Отправка уведомлений. */
    private final DailyNotifier notifier;
    /** Время ожидания между командами /daily. */
    private final Duration dailyCooldown;
    /** Часы для получения текущего времени. */
    private final Clock clock;

    /**
     * @param userRepository репозиторий для поиска пользователей
     * @param notifier       отправитель уведомлений
     * @param dailyCooldown  время ожидания между командами /daily
     * @param clock          часы для получения текущего времени
     */
    public DailyNotificationTask(
            UserRepository userRepository,
            DailyNotifier notifier,
            Duration dailyCooldown,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.notifier = notifier;
        this.dailyCooldown = dailyCooldown;
        this.clock = clock;
    }

    @Override
    public void run() {
        try {
            notifyUsers();
        } catch (Exception exception) {
            log.error("Daily notification run failed", exception);
        }
    }

    /**
     * Находит пользователей, готовых к получению награды, и уведомляет их.
     *
     * @throws UserNotFoundException если пользователь был удален до обновления статуса
     */
    private void notifyUsers() throws UserNotFoundException {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime threshold = now.minus(dailyCooldown);

        List<User> users = userRepository.findUsersToNotify(threshold);

        for (User user : users) {
            notifier.notifyDailyAvailable(user.userId());
            userRepository.updateDailyNotifiedAt(user.userId(), now);
        }
    }
}