package com.ua.sneakerstore.service;

import com.ua.sneakerstore.domain.Sneaker;
import com.ua.sneakerstore.exception.SneakerNotFoundException;
import com.ua.sneakerstore.repository.SneakerRepository;
import com.ua.sneakerstore.service.mapper.SneakerMapper;
import com.ua.sneakerstore.web.dto.PageDto;
import com.ua.sneakerstore.web.dto.SneakerCardDto;
import com.ua.sneakerstore.web.dto.SneakerDetailDto;
import com.ua.sneakerstore.web.dto.SneakerRequest;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SneakerServiceImplTest {

    @Mock
    private SneakerRepository repository;

    @Mock
    private SneakerMapper mapper;

    @Mock
    private SneakerReviewCleanup reviewCleanup;

    @InjectMocks
    private SneakerServiceImpl service;

    @Test
    void findAllWithoutCategoryUsesRepositoryFindAllAndMapsCards() {
        Sneaker sneaker = sneaker(1L);
        SneakerCardDto card = card(1L);
        when(repository.findAll()).thenReturn(List.of(sneaker));
        when(mapper.toCard(sneaker)).thenReturn(card);

        List<SneakerCardDto> result = service.findAll(null);

        assertEquals(List.of(card), result);
        verify(repository).findAll();
        verify(repository, never()).findByCategory("Бігові");
        verify(mapper).toCard(sneaker);
    }

    @Test
    void findAllWithCategoryTrimsFilterAndMapsResults() {
        Sneaker sneaker = sneaker(2L);
        SneakerCardDto card = card(2L);
        when(repository.findByCategory("Бігові")).thenReturn(List.of(sneaker));
        when(mapper.toCard(sneaker)).thenReturn(card);

        List<SneakerCardDto> result = service.findAll("  Бігові  ");

        assertEquals(List.of(card), result);
        verify(repository).findByCategory("Бігові");
        verify(repository, never()).findAll();
        verify(mapper).toCard(sneaker);
    }

    @Test
    void findPageReturnsMappedContentAndPaginationMetadata() {
        Sneaker first = sneaker(1L);
        Sneaker second = sneaker(2L);
        SneakerCardDto firstCard = card(1L);
        SneakerCardDto secondCard = card(2L);
        Pageable pageable = PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "price"));
        Page<Sneaker> sourcePage = new PageImpl<>(List.of(first, second), pageable, 3);
        when(repository.findAll(pageable)).thenReturn(sourcePage);
        when(mapper.toCard(first)).thenReturn(firstCard);
        when(mapper.toCard(second)).thenReturn(secondCard);

        PageDto<SneakerCardDto> result = service.findPage(0, 2, "price,desc", null);

        assertEquals(List.of(firstCard, secondCard), result.content());
        assertEquals(0, result.page());
        assertEquals(2, result.size());
        assertEquals(2, result.numberOfElements());
        assertEquals(3, result.totalElements());
        assertEquals(2, result.totalPages());
        assertEquals(true, result.first());
        assertEquals(false, result.last());
        assertEquals("price,desc", result.sort());
        verify(repository).findAll(pageable);
        verify(repository, never()).findByCategory(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void findPageUsesCategoryFilterWhenCategoryIsProvided() {
        Pageable pageable = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "brand"));
        Page<Sneaker> sourcePage = new PageImpl<>(List.of(sneaker(4L)), pageable, 6);
        when(repository.findByCategory("Бігові", pageable)).thenReturn(sourcePage);
        when(mapper.toCard(org.mockito.ArgumentMatchers.any(Sneaker.class)))
                .thenAnswer(invocation -> card(invocation.<Sneaker>getArgument(0).id()));

        PageDto<SneakerCardDto> result = service.findPage(1, 5, "brand,asc", " Бігові ");

        assertEquals(1, result.page());
        assertEquals(6, result.totalElements());
        assertEquals(2, result.totalPages());
        verify(repository).findByCategory("Бігові", pageable);
    }

    @Test
    void findPageRejectsOutOfRangePageSizeAndUnsupportedSort() {
        assertThrows(IllegalArgumentException.class, () -> service.findPage(-1, 10, "id,asc", null));
        assertThrows(IllegalArgumentException.class, () -> service.findPage(0, 101, "id,asc", null));
        assertThrows(IllegalArgumentException.class, () -> service.findPage(0, 10, "password,desc", null));
        verifyNoInteractions(repository, mapper);
    }


    @Test
    void searchTrimsQueryAndMapsResultsInRepositoryRelevanceOrder() {
        Sneaker first = sneaker(31L);
        Sneaker second = new Sneaker(32L, "Nike", "Pegasus", 43,
                new BigDecimal("4899.00"), "Синій", "Унісекс", "Бігові",
                "Текстиль", "Літо", "Гума", false, "/images/nike.svg",
                List.of("/images/nike.svg"), "Тестовий опис");
        SneakerCardDto firstCard = card(31L);
        SneakerCardDto secondCard = card(32L);
        when(repository.search("adidas waterproof")).thenReturn(List.of(first, second));
        when(mapper.toCard(first)).thenReturn(firstCard);
        when(mapper.toCard(second)).thenReturn(secondCard);

        List<SneakerCardDto> result = service.search("  adidas waterproof  ");

        assertEquals(List.of(firstCard, secondCard), result);
        verify(repository).search("adidas waterproof");
        verify(mapper).toCard(first);
        verify(mapper).toCard(second);
    }

    @Test
    void searchRejectsBlankOrTooLongQueryWithoutAccessingRepository() {
        assertThrows(IllegalArgumentException.class, () -> service.search("   "));
        assertThrows(IllegalArgumentException.class, () -> service.search("a".repeat(201)));
        verifyNoInteractions(repository, mapper);
    }

    @Test
    void findByIdReturnsMappedDetailsWhenSneakerExists() {
        Sneaker sneaker = sneaker(3L);
        SneakerDetailDto details = details(3L);
        when(repository.findById(3L)).thenReturn(Optional.of(sneaker));
        when(mapper.toDetail(sneaker)).thenReturn(details);

        SneakerDetailDto result = service.findById(3L);

        assertEquals(details, result);
        verify(repository).findById(3L);
        verify(mapper).toDetail(sneaker);
    }

    @Test
    void findByIdThrowsNotFoundWhenSneakerDoesNotExist() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(SneakerNotFoundException.class, () -> service.findById(404L));

        verifyNoInteractions(mapper);
    }

    @Test
    void createMapsRequestSavesSneakerAndReturnsDetails() {
        SneakerRequest request = request();
        Sneaker toSave = sneaker(null);
        Sneaker saved = sneaker(10L);
        SneakerDetailDto expected = details(10L);
        when(mapper.toDomain(request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(saved);
        when(mapper.toDetail(saved)).thenReturn(expected);

        SneakerDetailDto result = service.create(request);

        assertEquals(expected, result);
        verify(mapper).toDomain(request);
        verify(repository).save(toSave);
        verify(mapper).toDetail(saved);
    }

    @Test
    void updatePreservesIdAndReturnsUpdatedDetails() {
        SneakerRequest request = request();
        Sneaker existing = sneaker(7L);
        Sneaker mappedWithoutId = sneaker(null);
        Sneaker expectedToSave = mappedWithoutId.withId(7L);
        Sneaker saved = sneaker(7L);
        SneakerDetailDto expected = details(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(mapper.toDomain(request)).thenReturn(mappedWithoutId);
        when(repository.save(expectedToSave)).thenReturn(saved);
        when(mapper.toDetail(saved)).thenReturn(expected);

        SneakerDetailDto result = service.update(7L, request);

        assertEquals(expected, result);
        verify(repository).findById(7L);
        verify(repository).save(expectedToSave);
        verify(mapper).toDetail(saved);
    }

    @Test
    void updateThrowsNotFoundAndDoesNotMapOrSaveWhenIdIsUnknown() {
        SneakerRequest request = request();
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(SneakerNotFoundException.class, () -> service.update(404L, request));

        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(mapper);
    }

    @Test
    void deleteRemovesReviewsAndExistingSneaker() {
        when(repository.findById(5L)).thenReturn(Optional.of(sneaker(5L)));
        when(repository.deleteById(5L)).thenReturn(true);

        service.delete(5L);

        verify(repository).findById(5L);
        verify(reviewCleanup).deleteAllForSneaker(5L);
        verify(repository).deleteById(5L);
    }

    @Test
    void deleteThrowsNotFoundAndDoesNotTouchMongoWhenSneakerIsMissing() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(SneakerNotFoundException.class, () -> service.delete(404L));

        verify(repository).findById(404L);
        verifyNoInteractions(reviewCleanup);
        verify(repository, never()).deleteById(404L);
    }

    private static Sneaker sneaker(Long id) {
        return new Sneaker(id, "Adidas", "Ultraboost Light", 42,
                new BigDecimal("5299.00"), "Чорний / білий", "Унісекс", "Бігові",
                "Текстиль", "Демісезон", "Гума", false,
                "/images/adidas.svg", List.of("/images/adidas.svg"), "Опис тестової моделі");
    }

    private static SneakerCardDto card(Long id) {
        return new SneakerCardDto(id, "Adidas", "Ultraboost Light", 42,
                new BigDecimal("5299.00"), "Чорний / білий", "Бігові", "/images/adidas.svg");
    }

    private static SneakerDetailDto details(Long id) {
        return new SneakerDetailDto(id, "Adidas", "Ultraboost Light", 42,
                new BigDecimal("5299.00"), "Чорний / білий", "Унісекс", "Бігові",
                "Текстиль", "Демісезон", "Гума", false,
                "/images/adidas.svg", List.of("/images/adidas.svg"), "Опис тестової моделі");
    }

    private static SneakerRequest request() {
        return new SneakerRequest("Adidas", "Ultraboost Light", 42,
                new BigDecimal("5299.00"), "Чорний / білий", "Унісекс", "Бігові",
                "Текстиль", "Демісезон", "Гума", false,
                "/images/adidas.svg", List.of("/images/adidas.svg"), "Опис тестової моделі");
    }
}
