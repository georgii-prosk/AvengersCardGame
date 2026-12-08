package com.avengers.cardgame.scheduler;

import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.config.TestGameConfig;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.notification.DailyNotifier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/** Тесты для {@link DailyNotificationTask}. */
class DailyNotificationTaskTest {

    private final Instant NOW_INSTANT = Instant.parse("2026-10-21T12:00:00Z");
    private final LocalDateTime NOW = LocalDateTime.ofInstant(NOW_INSTANT, ZoneOffset.UTC);

    private InMemoryUserRepository userRepository;
    private List<Long> notified;
    private DailyNotifier notifier;
    private GameConfig config;
    private Clock clock;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        notified = new ArrayList<>();
        notifier = notified::add;
        config = new TestGameConfig().defaultConfig();
        clock = Clock.fixed(NOW_INSTANT, ZoneOffset.UTC);
    }

    private DailyNotificationTask task(DailyNotifier taskNotifier) {
        return new DailyNotificationTask(
                userRepository, taskNotifier, config.dailyCooldown(), clock);
    }

    private void saveUser(LocalDateTime lastDailyAt, LocalDateTime notifiedAt) throws Exception {
        userRepository.save(TestUser.of(1L, PlayerName.of("Hero"), null, 0, 0,
                LocalDateTime.now(), LocalDateTime.now(), lastDailyAt, notifiedAt));
    }

    @Test
    @DisplayName("Уведомляет игрока, у которого прошёл кулдаун")
    void notifiesUserWhenCooldownPassed() throws Exception {
        saveUser(NOW.minusHours(25), null);

        task(notifier).run();

        Assertions.assertEquals(1, notified.size());
        Assertions.assertEquals(1L, notified.getFirst());
    }

    @Test
    @DisplayName("Уведомляет ровно через 24 часа после награды")
    void notifiesExactlyAtCooldownBoundary() throws Exception {
        saveUser(NOW.minusHours(24), null);

        task(notifier).run();

        Assertions.assertEquals(1, notified.size());
    }

    @Test
    @DisplayName("Не уведомляет, пока кулдаун не прошёл")
    void doesNotNotifyBeforeCooldown() throws Exception {
        saveUser(NOW.minusHours(23), null);

        task(notifier).run();

        Assertions.assertEquals(0, notified.size());
    }

    @Test
    @DisplayName("Не уведомляет игроков, ещё ни разу не получавших /daily")
    void doesNotNotifyUsersWithoutDaily() throws Exception {
        saveUser(null, null);

        task(notifier).run();

        Assertions.assertEquals(0, notified.size());
    }

    @Test
    @DisplayName("Записывает время уведомления и не отправляет повторно")
    void marksNotifiedAndDoesNotRepeat() throws Exception {
        saveUser(NOW.minusHours(30), null);
        DailyNotificationTask task = task(notifier);

        task.run();
        task.run();

        Assertions.assertEquals(1, notified.size());
        Assertions.assertEquals(NOW, userRepository.findByUserId(1L).orElseThrow().dailyNotifiedAt());
    }

    @Test
    @DisplayName("Не уведомляет, если уведомление уже было после последней награды")
    void skipsAlreadyNotified() throws Exception {
        saveUser(NOW.minusHours(30), NOW.minusHours(5));

        task(notifier).run();

        Assertions.assertEquals(0, notified.size());
    }

    @Test
    @DisplayName("Уведомляет снова после новой награды")
    void notifiesAgainAfterNewDaily() throws Exception {
        saveUser(NOW.minusHours(25), NOW.minusHours(50));

        task(notifier).run();

        Assertions.assertEquals(1, notified.size());
    }
}