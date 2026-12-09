package com.ua.sneakerstore.web.dto;

import java.time.Instant;

public record SneakerReviewDto(
        String id,
        Long sneakerId,
        String author,
        Integer rating,
        String comment,
        Instant createdAt
) {
}
