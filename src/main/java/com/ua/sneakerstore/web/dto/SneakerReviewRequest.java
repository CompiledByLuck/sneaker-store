package com.ua.sneakerstore.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SneakerReviewRequest(
        @NotBlank(message = "Ім'я автора є обов'язковим")
        @Size(max = 80, message = "Ім'я автора не може перевищувати 80 символів")
        String author,

        @NotNull(message = "Оцінка є обов'язковою")
        @Min(value = 1, message = "Оцінка має бути від 1 до 5")
        @Max(value = 5, message = "Оцінка має бути від 1 до 5")
        Integer rating,

        @NotBlank(message = "Текст відгуку є обов'язковим")
        @Size(max = 2000, message = "Відгук не може перевищувати 2000 символів")
        String comment
) {
}
