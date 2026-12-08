package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.Hero;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

/**
 * Кодирует снимки колод в JSON и обратно.
 */
final class BattleDeckJsonCodec {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Кодирует колоду в JSON.
     *
     * @param deck колода
     * @return JSON-строка
     */
    String encode(List<Hero> deck) {
        try {
            return objectMapper.writeValueAsString(deck);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to encode battle deck", exception);
        }
    }

}
