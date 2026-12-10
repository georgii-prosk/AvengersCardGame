package com.avengers.cardgame.repository.impl;

import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PromoReward;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Кодирует и декодирует награды промокода в JSON для PostgreSQL JSONB.
 */
final class PromoRewardJsonCodec {

    /** Маппер JSON. */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Кодирует награды в JSON-массив.
     *
     * @param rewards награды
     * @return JSON-массив
     */
    String encode(List<PromoReward> rewards) {
        Objects.requireNonNull(rewards, "Rewards must not be null");
        ArrayNode array = objectMapper.createArrayNode();
        for (PromoReward reward : rewards) {
            array.add(toNode(reward));
        }
        try {
            return objectMapper.writeValueAsString(array);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to encode promo rewards", exception);
        }
    }

    /**
     * Декодирует награды из JSON-массива.
     *
     * @param json JSON-массив
     * @return награды
     */
    List<PromoReward> decode(String json) {
        Objects.requireNonNull(json, "JSON must not be null");
        JsonNode root;
        try {
            root = objectMapper.readTree(json);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid promo rewards JSON", exception);
        }
        if (root == null || !root.isArray()) {
            throw new IllegalArgumentException("Promo rewards JSON must be an array");
        }
        List<PromoReward> rewards = new ArrayList<>();
        for (int index = 0; index < root.size(); index++) {
            rewards.add(fromNode(root.get(index), index));
        }
        return List.copyOf(rewards);
    }

    /**
     * Преобразует награду в JSON-объект.
     *
     * @param reward награда
     * @return JSON-объект
     */
    private ObjectNode toNode(PromoReward reward) {
        Objects.requireNonNull(reward, "Reward must not be null");
        return switch (reward) {
            case PromoReward.Gems gems -> objectMapper.createObjectNode()
                    .put("type", "gems")
                    .put("amount", gems.amount());
            case PromoReward.Shards shards -> objectMapper.createObjectNode()
                    .put("type", "shards")
                    .put("amount", shards.amount());
            case PromoReward.HeroReward heroReward -> {
                ObjectNode node = objectMapper.createObjectNode().put("type", "hero");
                node.set("hero", toHeroNode(heroReward.hero()));
                yield node;
            }
            case PromoReward.RarityReward rarityReward -> objectMapper.createObjectNode()
                    .put("type", "rarity")
                    .put("rarity", rarityReward.rarity().name());
        };
    }

    /**
     * Преобразует героя в JSON-объект.
     *
     * @param hero герой
     * @return JSON-объект
     */
    private ObjectNode toHeroNode(Hero hero) {
        return objectMapper.createObjectNode()
                .put("id", hero.id())
                .put("name", hero.name())
                .put("rarity", hero.rarity().name())
                .put("attack", hero.attack())
                .put("defense", hero.defense())
                .put("health", hero.health())
                .put("description", hero.description());
    }

    /**
     * Преобразует JSON-объект в награду.
     *
     * @param node  JSON-объект
     * @param index индекс награды
     * @return награда
     */
    private PromoReward fromNode(JsonNode node, int index) {
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException(
                    "Reward at index " + index + " must be an object");
        }
        String type = requireText(node, "type", index);
        return switch (type) {
            case "gems" -> new PromoReward.Gems(requireInt(node, "amount", index));
            case "shards" -> new PromoReward.Shards(requireInt(node, "amount", index));
            case "hero" -> new PromoReward.HeroReward(fromHeroNode(node.get("hero"), index));
            case "rarity" -> new PromoReward.RarityReward(
                    parseRarity(requireText(node, "rarity", index), index));
            default -> throw new IllegalArgumentException(
                    "Unknown reward type at index " + index + ": " + type);
        };
    }

    /**
     * Преобразует JSON-объект в героя.
     *
     * @param node  JSON-объект героя
     * @param index индекс награды
     * @return герой
     */
    private Hero fromHeroNode(JsonNode node, int index) {
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException(
                    "Hero at reward index " + index + " must be an object");
        }
        return new Hero(
                requireId(node, index),
                requireText(node, "name", index),
                parseRarity(requireText(node, "rarity", index), index),
                requireInt(node, "attack", index),
                requireInt(node, "defense", index),
                requireInt(node, "health", index),
                requireText(node, "description", index)
        );
    }

    /**
     * Читает обязательное строковое поле.
     *
     * @param node  JSON-объект
     * @param field имя поля
     * @param index индекс награды
     * @return значение поля
     */
    private String requireText(JsonNode node, String field, int index) {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual()) {
            throw new IllegalArgumentException(
                    "Field '" + field + "' at reward index " + index + " must be a string");
        }
        return value.textValue();
    }

    /**
     * Читает обязательное целое поле.
     *
     * @param node  JSON-объект
     * @param field имя поля
     * @param index индекс награды
     * @return значение поля
     */
    private int requireInt(JsonNode node, String field, int index) {
        JsonNode value = node.get(field);
        if (value == null || !value.isInt()) {
            throw new IllegalArgumentException(
                    "Field '" + field + "' at reward index " + index + " must be an integer");
        }
        return value.intValue();
    }

    /**
     * Читает обязательный идентификатор героя.
     *
     * @param node  JSON-объект
     * @param index индекс награды
     * @return идентификатор
     */
    private long requireId(JsonNode node, int index) {
        JsonNode value = node.get("id");
        if (value == null || !value.isIntegralNumber()) {
            throw new IllegalArgumentException(
                    "Field 'id' at reward index " + index + " must be a number");
        }
        return value.longValue();
    }

    /**
     * Разбирает редкость героя.
     *
     * @param value строковое значение
     * @param index индекс награды
     * @return редкость
     */
    private HeroRarity parseRarity(String value, int index) {
        try {
            return HeroRarity.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid rarity at reward index " + index + ": " + value, exception);
        }
    }
}
