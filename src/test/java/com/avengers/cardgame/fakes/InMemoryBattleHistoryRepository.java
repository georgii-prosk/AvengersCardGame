package com.avengers.cardgame.fakes;

import com.avengers.cardgame.model.BattleHistoryEntry;
import com.avengers.cardgame.repository.BattleHistoryRepository;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий истории боёв в памяти.
 */
public class InMemoryBattleHistoryRepository implements BattleHistoryRepository {

    private final List<BattleHistoryEntry> entries = new ArrayList<>();

    @Override
    public void record(@NotNull BattleHistoryEntry entry) {
        entries.add(entry);
    }

    @Override
    public @NotNull Optional<Instant> findLastBattleAt(long userId) {
        return entries.stream()
                .filter(entry -> entry.attackerId() == userId)
                .map(BattleHistoryEntry::occurredAt)
                .max(Comparator.naturalOrder());
    }

    @Override
    public boolean hasRecentRewardedBattle(long userId, long opponentId, @NotNull Instant since) {
        return entries.stream()
                .filter(BattleHistoryEntry::rewarded)
                .filter(entry -> entry.occurredAt().isAfter(since))
                .anyMatch(entry -> samePair(entry, userId, opponentId));
    }

    /**
     * @return сохранённые записи
     */
    public List<BattleHistoryEntry> entries() {
        return List.copyOf(entries);
    }

    private boolean samePair(BattleHistoryEntry entry, long firstId, long secondId) {
        return entry.defenderId() != null
                && ((entry.attackerId() == firstId && entry.defenderId() == secondId)
                || (entry.attackerId() == secondId && entry.defenderId() == firstId));
    }
}
