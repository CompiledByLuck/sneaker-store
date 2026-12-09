package com.ua.sneakerstore.service;

import com.ua.sneakerstore.domain.Sneaker;
import com.ua.sneakerstore.exception.SneakerNotFoundException;
import com.ua.sneakerstore.repository.SneakerRepository;
import com.ua.sneakerstore.service.mapper.SneakerMapper;
import com.ua.sneakerstore.web.dto.PageDto;
import com.ua.sneakerstore.web.dto.SneakerCardDto;
import com.ua.sneakerstore.web.dto.SneakerDetailDto;
import com.ua.sneakerstore.web.dto.SneakerRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class SneakerServiceImpl implements SneakerService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORTABLE_FIELDS = Set.of(
            "id", "brand", "model", "size", "price", "color", "gender", "category", "season"
    );

    private final SneakerRepository repository;
    private final SneakerMapper mapper;
    private final SneakerReviewCleanup reviewCleanup;

    public SneakerServiceImpl(SneakerRepository repository,
                              SneakerMapper mapper,
                              SneakerReviewCleanup reviewCleanup) {
        this.repository = repository;
        this.mapper = mapper;
        this.reviewCleanup = reviewCleanup;
    }

    @Override
    public List<SneakerCardDto> findAll(String category) {
        List<Sneaker> sneakers = (category == null || category.isBlank())
                ? repository.findAll()
                : repository.findByCategory(category.trim());
        return sneakers.stream().map(mapper::toCard).toList();
    }

    @Override
    public PageDto<SneakerCardDto> findPage(int page, int size, String sort, String category) {
        if (page < 0) {
            throw new IllegalArgumentException("Параметр page не може бути від'ємним");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Параметр size має бути в межах 1–100");
        }

        SortSpec sortSpec = parseSort(sort);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(sortSpec.direction(), sortSpec.property()));

        Page<Sneaker> sneakersPage = (category == null || category.isBlank())
                ? repository.findAll(pageable)
                : repository.findByCategory(category.trim(), pageable);

        Page<SneakerCardDto> cardPage = sneakersPage.map(mapper::toCard);
        return PageDto.from(cardPage, sortSpec.normalized());
    }

    @Override
    public List<SneakerCardDto> search(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Параметр q не може бути порожнім");
        }
        String normalizedQuery = query.trim();
        if (normalizedQuery.length() > 200) {
            throw new IllegalArgumentException("Параметр q не може перевищувати 200 символів");
        }
        return repository.search(normalizedQuery).stream().map(mapper::toCard).toList();
    }

    @Override
    public SneakerDetailDto findById(Long id) {
        Sneaker sneaker = repository.findById(id)
                .orElseThrow(() -> new SneakerNotFoundException(id));
        return mapper.toDetail(sneaker);
    }

    @Override
    public SneakerDetailDto create(SneakerRequest request) {
        Sneaker sneaker = mapper.toDomain(request);
        return mapper.toDetail(repository.save(sneaker));
    }

    @Override
    public SneakerDetailDto update(Long id, SneakerRequest request) {
        repository.findById(id)
                .orElseThrow(() -> new SneakerNotFoundException(id));
        Sneaker sneaker = mapper.toDomain(request).withId(id);
        return mapper.toDetail(repository.save(sneaker));
    }

    @Override
    public void delete(Long id) {
        repository.findById(id).orElseThrow(() -> new SneakerNotFoundException(id));

        // Відгуки зберігаються окремо в MongoDB, тому їх прибирає окремий порт застосунку.
        // Єдиної транзакції між PostgreSQL і MongoDB немає.
        reviewCleanup.deleteAllForSneaker(id);

        if (!repository.deleteById(id)) {
            throw new SneakerNotFoundException(id);
        }
    }

    private SortSpec parseSort(String rawSort) {
        String value = rawSort == null || rawSort.isBlank() ? "id,asc" : rawSort.trim();
        String[] parts = value.split(",", -1);
        if (parts.length < 1 || parts.length > 2) {
            throw new IllegalArgumentException("Формат sort: поле,напрямок (наприклад price,desc)");
        }

        String property = parts[0].trim();
        if (!SORTABLE_FIELDS.contains(property)) {
            throw new IllegalArgumentException("Сортування за полем '" + property + "' не підтримується");
        }

        String rawDirection = parts.length == 2 ? parts[1].trim() : "asc";
        Sort.Direction direction;
        try {
            direction = Sort.Direction.fromString(rawDirection);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Напрямок сортування має бути asc або desc");
        }

        return new SortSpec(property, direction,
                property + "," + direction.name().toLowerCase());
    }

    private record SortSpec(String property, Sort.Direction direction, String normalized) { }
}
