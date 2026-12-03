package com.ua.sneakerstore.web.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Власний HTTP-контракт сторінки, що не розкриває внутрішню реалізацію Spring Page. */
public record PageDto<T>(
        List<T> content,
        int page,
        int size,
        int numberOfElements,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        boolean empty,
        String sort
) {
    public PageDto {
        content = List.copyOf(content);
    }

    public static <T> PageDto<T> from(Page<T> page, String sort) {
        return new PageDto<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getNumberOfElements(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast(),
                page.isEmpty(),
                sort
        );
    }
}
