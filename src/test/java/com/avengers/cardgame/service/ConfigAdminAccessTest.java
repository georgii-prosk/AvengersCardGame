package com.avengers.cardgame.service;

import com.avengers.cardgame.service.impl.ConfigAdminAccess;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

/**
 * Тесты для {@link ConfigAdminAccess}.
 */
class ConfigAdminAccessTest {

    @Test
    @DisplayName("Распознаёт администратора из списка")
    void recognizesAdmin() {
        AdminAccess access = new ConfigAdminAccess(Set.of(1L, 2L));

        Assertions.assertTrue(access.isAdmin(1L));
        Assertions.assertTrue(access.isAdmin(2L));
        Assertions.assertFalse(access.isAdmin(3L));
    }
}
