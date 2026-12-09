package com.ua.sneakerstore.persistence.mongo;

import com.ua.sneakerstore.document.SneakerReviewDocument;
import com.ua.sneakerstore.repository.SneakerReviewStore;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MongoSneakerReviewStore implements SneakerReviewStore {

    private final SneakerReviewMongoRepository mongoRepository;

    public MongoSneakerReviewStore(
            SneakerReviewMongoRepository mongoRepository
    ) {
        this.mongoRepository = mongoRepository;
    }

    @Override
    public SneakerReviewDocument save(SneakerReviewDocument document) {
        return mongoRepository.save(document);
    }

    @Override
    public Optional<SneakerReviewDocument> findById(String id) {
        return mongoRepository.findById(id);
    }

    @Override
    public List<SneakerReviewDocument> findAllBySneakerIdOrderByCreatedAtDesc(
            Long sneakerId
    ) {
        return mongoRepository.findAllBySneakerIdOrderByCreatedAtDesc(sneakerId);
    }

    @Override
    public void delete(SneakerReviewDocument document) {
        mongoRepository.delete(document);
    }

    @Override
    public long deleteAllBySneakerId(Long sneakerId) {
        return mongoRepository.deleteAllBySneakerId(sneakerId);
    }
}