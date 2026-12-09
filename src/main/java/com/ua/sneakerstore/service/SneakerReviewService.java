package com.ua.sneakerstore.service;

import com.ua.sneakerstore.web.dto.SneakerReviewDto;
import com.ua.sneakerstore.web.dto.SneakerReviewRequest;

import java.util.List;

public interface SneakerReviewService {
    SneakerReviewDto create(Long sneakerId, SneakerReviewRequest request);

    List<SneakerReviewDto> findAll(Long sneakerId);

    void delete(Long sneakerId, String reviewId);
}
