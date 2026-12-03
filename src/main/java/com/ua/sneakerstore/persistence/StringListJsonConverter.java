package com.ua.sneakerstore.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

/** Серіалізує список URL зображень у JSON для зберігання у PostgreSQL TEXT. */
public final class StringListJsonConverter {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() { };

    private StringListJsonConverter() {
    }

    public static String toJson(List<String> images) {
        try {
            return OBJECT_MAPPER.writeValueAsString(images == null ? List.of() : images);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Не вдалося серіалізувати список зображень", exception);
        }
    }

    public static List<String> fromJson(String databaseValue) {
        if (databaseValue == null || databaseValue.isBlank()) {
            return List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(databaseValue, STRING_LIST_TYPE);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("У БД збережено некоректний JSON списку зображень", exception);
        }
    }
}
