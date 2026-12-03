package com.ua.sneakerstore.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

/** Вхідні дані для створення або повного оновлення позиції каталогу. ID задає сервер. */
public record SneakerRequest(
        @NotBlank(message = "Бренд є обов'язковим")
        String brand,
        @NotBlank(message = "Модель є обов'язковою")
        String model,
        @NotNull(message = "Розмір є обов'язковим")
        @Min(value = 1, message = "Розмір має бути додатним")
        @Max(value = 60, message = "Розмір не може перевищувати 60")
        Integer size,
        @NotNull(message = "Ціна є обов'язковою")
        @DecimalMin(value = "0.01", message = "Ціна має бути більшою за 0")
        BigDecimal price,
        @NotBlank(message = "Колір є обов'язковим")
        String color,
        String gender,
        @NotBlank(message = "Категорія є обов'язковою")
        String category,
        String material,
        String season,
        String soleMaterial,
        @NotNull(message = "Необхідно вказати, чи є взуття водонепроникним")
        Boolean waterproof,
        String coverUrl,
        List<String> images,
        String description
) {
}
