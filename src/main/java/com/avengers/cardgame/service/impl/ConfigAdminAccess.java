package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.service.AdminAccess;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Set;

/**
 * Проверка администратора по списку из конфигурации.
 */
public final class ConfigAdminAccess implements AdminAccess {

    /** Идентификаторы администраторов. */
    private final Set<Long> adminIds;

    /**
     * @param adminIds идентификаторы администраторов
     */
    public ConfigAdminAccess(@NotNull Set<Long> adminIds) {
        this.adminIds = Set.copyOf(Objects.requireNonNull(adminIds,
                "Admin ids must not be null"));
    }

    @Override
    public boolean isAdmin(long userId) {
        return adminIds.contains(userId);
    }
}
