package com.ua.sneakerstore.service;

import com.ua.sneakerstore.document.SneakerReviewDocument;
import com.ua.sneakerstore.exception.SneakerNotFoundException;
import com.ua.sneakerstore.exception.SneakerReviewNotFoundException;
import com.ua.sneakerstore.repository.SneakerReviewStore;
import com.ua.sneakerstore.repository.SneakerRepository;
import com.ua.sneakerstore.web.dto.SneakerReviewDto;
import com.ua.sneakerstore.web.dto.SneakerReviewRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/** Бізнес-сервіс документів MongoDB; PostgreSQL перевіряє існування основної сутності. */
@Service
public class SneakerReviewServiceImpl implements SneakerReviewService, SneakerReviewCleanup {

    private final SneakerRepository sneakerRepository;
    private final SneakerReviewStore reviewRepository;

    public SneakerReviewServiceImpl(SneakerRepository sneakerRepository,
                                    SneakerReviewStore reviewRepository) {
        this.sneakerRepository = sneakerRepository;
        this.reviewRepository = reviewRepository;
    }

    @Override
    public SneakerReviewDto create(Long sneakerId, SneakerReviewRequest request) {
        ensureSneakerExists(sneakerId);

        SneakerReviewDocument document = new SneakerReviewDocument(
                null,
                sneakerId,
                request.author().trim(),
                request.rating(),
                request.comment().trim(),
                Instant.now()
        );
        return toDto(reviewRepository.save(document));
    }

    @Override
    public List<SneakerReviewDto> findAll(Long sneakerId) {
        ensureSneakerExists(sneakerId);
        return reviewRepository.findAllBySneakerIdOrderByCreatedAtDesc(sneakerId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public void delete(Long sneakerId, String reviewId) {
        ensureSneakerExists(sneakerId);
        SneakerReviewDocument document = reviewRepository.findById(reviewId)
                .filter(review -> sneakerId.equals(review.getSneakerId()))
                .orElseThrow(() -> new SneakerReviewNotFoundException(reviewId));
        reviewRepository.delete(document);
    }

    @Override
    public void deleteAllForSneaker(Long sneakerId) {
        reviewRepository.deleteAllBySneakerId(sneakerId);
    }

    private void ensureSneakerExists(Long sneakerId) {
        sneakerRepository.findById(sneakerId)
                .orElseThrow(() -> new SneakerNotFoundException(sneakerId));
    }

    private SneakerReviewDto toDto(SneakerReviewDocument document) {
        return new SneakerReviewDto(
                document.getId(),
                document.getSneakerId(),
                document.getAuthor(),
                document.getRating(),
                document.getComment(),
                document.getCreatedAt()
        );
    }
}
