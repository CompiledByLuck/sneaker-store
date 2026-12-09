package com.ua.sneakerstore.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository integration tests against a real PostgreSQL container.
 * Each test removes Liquibase seed rows and creates only the data it needs.
 */
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.liquibase.enabled=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class SneakerJpaRepositoryTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("sneaker_repository_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private SneakerJpaRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearDatabaseAndFlush() {
        repository.deleteAllInBatch();
        repository.flush();
    }

    @Test
    void migrationCreatesTsvectorColumnGinIndexAndTrigger() {
        Integer vectorColumns = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_name = 'sneakers' AND column_name = 'search_vector'
                  AND udt_name = 'tsvector'
                """, Integer.class);
        Integer ginIndexes = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM pg_indexes
                WHERE tablename = 'sneakers' AND indexname = 'idx_sneakers_search_vector'
                  AND indexdef ILIKE '%USING gin%'
                """, Integer.class);
        Integer triggers = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM pg_trigger
                WHERE tgname = 'sneakers_search_vector_trigger' AND NOT tgisinternal
                """, Integer.class);

        assertThat(vectorColumns).isEqualTo(1);
        assertThat(ginIndexes).isEqualTo(1);
        assertThat(triggers).isEqualTo(1);
    }

    @Test
    void fullTextSearchMatchesAWholeWordButNotItsSubstring() {
        repository.saveAndFlush(sneaker("Adidas", "Ultraboost Light", "Бігові",
                "Модель для регулярного бігу."));

        assertThat(repository.searchFullText("ultraboost"))
                .extracting(SneakerEntity::getModel)
                .containsExactly("Ultraboost Light");
        assertThat(repository.searchFullText("boost")).isEmpty();
    }

    @Test
    void multipleSearchWordsAreCombinedWithAnd() {
        repository.saveAllAndFlush(List.of(
                sneaker("Adidas", "Trail Runner", "Трейлові", "Waterproof model for difficult trail routes."),
                sneaker("Adidas", "Road Runner", "Бігові", "Легка модель для асфальту."),
                sneaker("Puma", "Waterproof Hiker", "Трейлові", "Водонепроникне взуття для походів.")
        ));

        assertThat(repository.searchFullText("adidas waterproof"))
                .extracting(SneakerEntity::getModel)
                .containsExactly("Trail Runner");
    }

    @Test
    void searchResultsAreOrderedByTsRankRelevance() {
        repository.saveAllAndFlush(List.of(
                sneaker("Puma", "City Sneaker", "Повсякденні", "Adidas модель згадується лише в описі товару."),
                sneaker("Adidas", "Supernova Rise", "Бігові", "Легка модель для тренувань.")
        ));

        assertThat(repository.searchFullText("adidas"))
                .extracting(SneakerEntity::getBrand)
                .containsExactly("Adidas", "Puma");
    }


    @Test
    void triggerRefreshesSearchVectorAfterTextFieldsAreUpdated() {
        SneakerEntity entity = repository.saveAndFlush(
                sneaker("Adidas", "Original Model", "Бігові", "oldtoken"));
        entity.setDescription("newtoken");
        repository.saveAndFlush(entity);

        assertThat(repository.searchFullText("oldtoken")).isEmpty();
        assertThat(repository.searchFullText("newtoken"))
                .extracting(SneakerEntity::getModel)
                .containsExactly("Original Model");
    }

    @Test
    void categoryFilterIsCaseInsensitiveAndCanBeCombinedWithPagination() {
        repository.saveAllAndFlush(List.of(
                sneaker("Adidas", "Model A", "Бігові", "Опис A"),
                sneaker("Nike", "Model B", "Бігові", "Опис B"),
                sneaker("Puma", "Model C", "Повсякденні", "Опис C")
        ));

        Page<SneakerEntity> page = repository.findAllByCategoryIgnoreCase(
                "бігові", PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "brand")));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page.getContent())
                .extracting(SneakerEntity::getBrand)
                .containsExactly("Adidas");
    }

    private static SneakerEntity sneaker(String brand, String model, String category, String description) {
        SneakerEntity entity = new SneakerEntity();
        entity.setBrand(brand);
        entity.setModel(model);
        entity.setSize(42);
        entity.setPrice(new BigDecimal("4999.00"));
        entity.setColor("Black");
        entity.setGender("Унісекс");
        entity.setCategory(category);
        entity.setMaterial("Textile");
        entity.setSeason("All season");
        entity.setSoleMaterial("Rubber");
        entity.setWaterproof(false);
        entity.setCoverUrl("/images/test.svg");
        entity.setImagesJson("[]");
        entity.setDescription(description);
        return entity;
    }
}
