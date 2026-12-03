package com.ua.sneakerstore.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.sneakerstore.persistence.SneakerEntity;
import com.ua.sneakerstore.persistence.SneakerJpaRepository;
import com.ua.sneakerstore.persistence.StringListJsonConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Повні інтеграційні тести API та PostgreSQL у тимчасовому контейнері. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SneakerPostgresIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("sneaker_test")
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
    private MockMvc mockMvc;

    @Autowired
    private SneakerJpaRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    /** Перевірка до першого тесту: Liquibase сам створив таблицю та додав 20 записів. */
    @org.junit.jupiter.api.BeforeAll
    void liquibaseCreatesSchemaAndSeedCatalog() {
        org.junit.jupiter.api.Assertions.assertEquals(20, repository.count(),
                "Liquibase має додати 20 початкових товарів на чисту БД");
    }

    /** Кожен тест починає роботу з чистої таблиці й створює власні тестові дані. */
    @BeforeEach
    void cleanDatabaseBeforeEachTest() {
        repository.deleteAllInBatch();
    }

    @Test
    void firstPageContainsMetadataAndSortedCards() throws Exception {
        insertNumberedSneakers(12, "Тестова бігова", "Бігові");

        mockMvc.perform(get("/api/sneakers/page")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.numberOfElements").value(10))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.sort").value("price,desc"))
                .andExpect(jsonPath("$.content[0].price").value(2200.00));
    }

    @Test
    void secondPageReturnsRemainingRecordsWithoutRepeatingFirstPage() throws Exception {
        insertNumberedSneakers(12, "Тестова модель", "Бігові");

        mockMvc.perform(get("/api/sneakers/page")
                        .param("page", "1")
                        .param("size", "10")
                        .param("sort", "id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].model").value("Тестова модель 11"));
    }

    @Test
    void categoryFilterIsAppliedBeforePagination() throws Exception {
        repository.saveAll(List.of(
                entity("Adidas", "Run A", "Бігові", "3000.00"),
                entity("Nike", "Run B", "Бігові", "4000.00"),
                entity("Puma", "City C", "Повсякденні", "2500.00")
        ));

        mockMvc.perform(get("/api/sneakers/page")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "brand,asc")
                        .param("category", "бігові"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].category").value("Бігові"));
    }

    @Test
    void crudOperationsPersistChangesInPostgres() throws Exception {
        String createJson = """
                {
                  "brand":"On Running",
                  "model":"Cloudrunner 2",
                  "size":43,
                  "price":5999.00,
                  "color":"Чорний",
                  "gender":"Унісекс",
                  "category":"Бігові",
                  "material":"Текстиль",
                  "season":"Демісезон",
                  "soleMaterial":"Гума",
                  "waterproof":false,
                  "coverUrl":"/images/adidas-ultraboost.svg",
                  "images":["/images/adidas-ultraboost.svg"],
                  "description":"Інтеграційний запис для перевірки PostgreSQL."
                }
                """;

        String createdJson = mockMvc.perform(post("/api/sneakers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brand").value("On Running"))
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(createdJson);
        long id = created.get("id").asLong();

        mockMvc.perform(get("/api/sneakers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("Cloudrunner 2"))
                .andExpect(jsonPath("$.images[0]").value("/images/adidas-ultraboost.svg"));

        String updateJson = createJson.replace("Cloudrunner 2", "Cloudrunner 2 Updated")
                .replace("5999.00", "6299.00");
        mockMvc.perform(put("/api/sneakers/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("Cloudrunner 2 Updated"))
                .andExpect(jsonPath("$.price").value(6299.00));

        mockMvc.perform(delete("/api/sneakers/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/sneakers/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }


    @Test
    void fullTextSearchFindsWordsAndOrdersByRelevance() throws Exception {
        SneakerEntity brandMatch = entity("Adidas", "Trail Runner", "Трейлові", "6500.00");
        brandMatch.setDescription("Waterproof model for difficult trail routes.");
        SneakerEntity descriptionMatch = entity("Puma", "City Runner", "Повсякденні", "3200.00");
        descriptionMatch.setDescription("У цьому описі згадується лише Adidas.");
        repository.saveAllAndFlush(List.of(brandMatch, descriptionMatch));

        mockMvc.perform(get("/api/sneakers/search").param("q", "adidas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].brand").value("Adidas"))
                .andExpect(jsonPath("$[1].brand").value("Puma"));

        mockMvc.perform(get("/api/sneakers/search").param("q", "adidas waterproof"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].model").value("Trail Runner"));
    }

    @Test
    void invalidPageAndSortReturnStructuredBadRequest() throws Exception {
        mockMvc.perform(get("/api/sneakers/page").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/sneakers/page"));

        mockMvc.perform(get("/api/sneakers/page").param("sort", "notAField,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.parameter").isNotEmpty());
    }

    private void insertNumberedSneakers(int count, String modelPrefix, String category) {
        List<SneakerEntity> sneakers = IntStream.rangeClosed(1, count)
                .mapToObj(index -> entity("Brand %02d".formatted(index),
                        modelPrefix + " " + index, category,
                        BigDecimal.valueOf(1000L + index * 100L).toPlainString()))
                .toList();
        repository.saveAll(sneakers);
    }

    private static SneakerEntity entity(String brand, String model, String category, String price) {
        SneakerEntity entity = new SneakerEntity();
        entity.setBrand(brand);
        entity.setModel(model);
        entity.setSize(42);
        entity.setPrice(new BigDecimal(price));
        entity.setColor("Тестовий колір");
        entity.setGender("Унісекс");
        entity.setCategory(category);
        entity.setMaterial("Текстиль");
        entity.setSeason("Демісезон");
        entity.setSoleMaterial("Гума");
        entity.setWaterproof(false);
        entity.setCoverUrl("/images/adidas-ultraboost.svg");
        entity.setImagesJson(StringListJsonConverter.toJson(List.of("/images/adidas-ultraboost.svg")));
        entity.setDescription("Дані створені безпосередньо в інтеграційному тесті.");
        return entity;
    }
}
