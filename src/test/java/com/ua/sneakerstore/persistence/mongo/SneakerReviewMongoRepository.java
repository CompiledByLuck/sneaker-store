package com.ua.sneakerstore.persistence.mongo;

import com.ua.sneakerstore.document.SneakerReviewDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface SneakerReviewMongoRepository
        extends MongoRepository<SneakerReviewDocument, String> {

    List<SneakerReviewDocument> findAllBySneakerIdOrderByCreatedAtDesc(
            Long sneakerId
    );

    long deleteAllBySneakerId(Long sneakerId);
}