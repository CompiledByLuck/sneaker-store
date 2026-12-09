package com.ua.sneakerstore.repository;

import com.ua.sneakerstore.document.SneakerReviewDocument;

import java.util.List;
import java.util.Optional;

/** Порт доступу до документів відгуків; сервіс не залежить від MongoDB API. */
public interface SneakerReviewStore {
    SneakerReviewDocument save(SneakerReviewDocument document);

    Optional<SneakerReviewDocument> findById(String id);

    List<SneakerReviewDocument> findAllBySneakerIdOrderByCreatedAtDesc(Long sneakerId);

    void delete(SneakerReviewDocument document);

    long deleteAllBySneakerId(Long sneakerId);
}
