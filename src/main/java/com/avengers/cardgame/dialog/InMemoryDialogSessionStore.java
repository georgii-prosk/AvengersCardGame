package com.avengers.cardgame.dialog;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Хранилище диалоговых сессий в памяти.
 */
public final class InMemoryDialogSessionStore implements DialogSessionStore {

    private final ConcurrentMap<Long, DialogSession> sessions = new ConcurrentHashMap<>();

    @Override
    public Optional<DialogSession> findByUser(long userId) {
        return Optional.ofNullable(sessions.get(userId));
    }

    @Override
    public void save(DialogSession session) {
        sessions.put(session.userId(), session);
    }

    @Override
    public void remove(long userId) {
        sessions.remove(userId);
    }

    @Override
    public void removeExpired(Instant now, Duration ttl) {
        sessions.forEach((userId, session) -> {
            if (!session.updatedAt().plus(ttl).isAfter(now)) {
                sessions.remove(userId, session);
            }
        });
    }
}
