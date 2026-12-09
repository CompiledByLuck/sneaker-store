package com.ua.sneakerstore.service;

import com.ua.sneakerstore.document.SneakerReviewDocument;
import com.ua.sneakerstore.domain.Sneaker;
import com.ua.sneakerstore.exception.SneakerNotFoundException;
import com.ua.sneakerstore.exception.SneakerReviewNotFoundException;
import com.ua.sneakerstore.repository.SneakerReviewStore;
import com.ua.sneakerstore.repository.SneakerRepository;
import com.ua.sneakerstore.web.dto.SneakerReviewDto;
import com.ua.sneakerstore.web.dto.SneakerReviewRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SneakerReviewServiceImplTest {

    @Mock
    private SneakerRepository sneakerRepository;

    @Mock
    private SneakerReviewStore reviewRepository;

    @InjectMocks
    private SneakerReviewServiceImpl service;

    @Test
    void createChecksPostgresAndPersistsMongoDocument() {
        when(sneakerRepository.findById(12L)).thenReturn(Optional.of(sneaker(12L)));
        when(reviewRepository.save(any(SneakerReviewDocument.class))).thenAnswer(invocation -> {
            SneakerReviewDocument document = invocation.getArgument(0);
            document.setId("review-1");
            return document;
        });

        SneakerReviewDto result = service.create(12L,
                new SneakerReviewRequest("  Olena  ", 5, "  Дуже зручні кросівки  "));

        assertEquals("review-1", result.id());
        assertEquals(12L, result.sneakerId());
        assertEquals("Olena", result.author());
        assertEquals(5, result.rating());
        assertEquals("Дуже зручні кросівки", result.comment());
        assertNotNull(result.createdAt());
        verify(sneakerRepository).findById(12L);
        verify(reviewRepository).save(any(SneakerReviewDocument.class));
    }

    @Test
    void createReturns404AndDoesNotWriteMongoWhenSneakerIsMissing() {
        when(sneakerRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(SneakerNotFoundException.class,
                () -> service.create(404L, new SneakerReviewRequest("Olena", 5, "Добре")));

        verify(sneakerRepository).findById(404L);
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void findAllUsesDerivedQueryAfterCheckingPostgres() {
        when(sneakerRepository.findById(12L)).thenReturn(Optional.of(sneaker(12L)));
        SneakerReviewDocument document = review("review-2", 12L, "Ihor", 4, Instant.parse("2026-01-01T10:00:00Z"));
        when(reviewRepository.findAllBySneakerIdOrderByCreatedAtDesc(12L)).thenReturn(List.of(document));

        List<SneakerReviewDto> result = service.findAll(12L);

        assertEquals(1, result.size());
        assertEquals("review-2", result.getFirst().id());
        verify(reviewRepository).findAllBySneakerIdOrderByCreatedAtDesc(12L);
    }

    @Test
    void deleteOnlyDeletesReviewBelongingToRequestedSneaker() {
        when(sneakerRepository.findById(12L)).thenReturn(Optional.of(sneaker(12L)));
        when(reviewRepository.findById("review-other-sneaker"))
                .thenReturn(Optional.of(review("review-other-sneaker", 99L, "Ihor", 3, Instant.now())));

        assertThrows(SneakerReviewNotFoundException.class,
                () -> service.delete(12L, "review-other-sneaker"));

        verify(reviewRepository, never()).delete(any(SneakerReviewDocument.class));
    }

    @Test
    void deletingMainSneakerCleansItsMongoReviews() {
        service.deleteAllForSneaker(12L);
        verify(reviewRepository).deleteAllBySneakerId(12L);
    }

    private static Sneaker sneaker(Long id) {
        return new Sneaker(id, "Adidas", "Ultraboost", 42, new BigDecimal("5000.00"),
                "Чорний", "Унісекс", "Бігові", "Текстиль", "Демісезон", "Гума",
                false, "/images/adidas.svg", List.of("/images/adidas.svg"), "Опис");
    }

    private static SneakerReviewDocument review(String id, Long sneakerId, String author,
                                                 Integer rating, Instant createdAt) {
        return new SneakerReviewDocument(id, sneakerId, author, rating, "Зручна модель", createdAt);
    }
}
