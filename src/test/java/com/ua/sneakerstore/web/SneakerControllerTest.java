package com.ua.sneakerstore.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.sneakerstore.exception.GlobalExceptionHandler;
import com.ua.sneakerstore.exception.SneakerNotFoundException;
import com.ua.sneakerstore.service.SneakerService;
import com.ua.sneakerstore.web.dto.PageDto;
import com.ua.sneakerstore.web.dto.SneakerCardDto;
import com.ua.sneakerstore.web.dto.SneakerDetailDto;
import com.ua.sneakerstore.web.dto.SneakerRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SneakerController.class)
@Import(GlobalExceptionHandler.class)
class SneakerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SneakerService sneakerService;

    @Test
    void getAllReturnsCardDtos() throws Exception {
        when(sneakerService.findAll(null)).thenReturn(List.of(card(1L)));

        mockMvc.perform(get("/api/sneakers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].brand").value("Adidas"))
                .andExpect(jsonPath("$[0].description").doesNotExist());
    }

    @Test
    void getAllPassesCategoryFilterToService() throws Exception {
        when(sneakerService.findAll("Бігові")).thenReturn(List.of(card(1L)));

        mockMvc.perform(get("/api/sneakers").param("category", "Бігові"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Бігові"));

        verify(sneakerService).findAll("Бігові");
    }

    @Test
    void getPageReturnsPageMetadataAndCards() throws Exception {
        PageDto<SneakerCardDto> page = new PageDto<>(
                List.of(card(1L)), 0, 10, 1, 21, 3, true, false, false, "price,desc");
        when(sneakerService.findPage(0, 10, "price,desc", null)).thenReturn(page);

        mockMvc.perform(get("/api/sneakers/page")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].brand").value("Adidas"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(21))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.sort").value("price,desc"));

        verify(sneakerService).findPage(0, 10, "price,desc", null);
    }


    @Test
    void fullTextSearchPassesQueryToServiceAndReturnsCards() throws Exception {
        when(sneakerService.search("adidas waterproof")).thenReturn(List.of(card(7L)));

        mockMvc.perform(get("/api/sneakers/search").param("q", "adidas waterproof"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].brand").value("Adidas"))
                .andExpect(jsonPath("$[0].description").doesNotExist());

        verify(sneakerService).search("adidas waterproof");
    }

    @Test
    void fullTextSearchRejectsBlankQueryWithStructured400() throws Exception {
        when(sneakerService.search("   "))
                .thenThrow(new IllegalArgumentException("Параметр q не може бути порожнім"));

        mockMvc.perform(get("/api/sneakers/search").param("q", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Параметр q не може бути порожнім"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/search"));
    }

    @Test
    void getOneReturnsSneakerDetails() throws Exception {
        when(sneakerService.findById(1L)).thenReturn(details(1L));

        mockMvc.perform(get("/api/sneakers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.model").value("Ultraboost Light"))
                .andExpect(jsonPath("$.images.length()").value(1));
    }

    @Test
    void createReturns201AndDetailDto() throws Exception {
        when(sneakerService.create(any(SneakerRequest.class))).thenReturn(details(12L));

        mockMvc.perform(post("/api/sneakers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.brand").value("Adidas"));
    }

    @Test
    void updateReturnsUpdatedDetails() throws Exception {
        when(sneakerService.update(eq(1L), any(SneakerRequest.class))).thenReturn(details(1L));

        mockMvc.perform(put("/api/sneakers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.model").value("Ultraboost Light"));
    }

    @Test
    void deleteReturns204WithoutBody() throws Exception {
        doNothing().when(sneakerService).delete(1L);

        mockMvc.perform(delete("/api/sneakers/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(sneakerService).delete(1L);
    }

    @Test
    void invalidPaginationParameterReturnsStructured400() throws Exception {
        when(sneakerService.findPage(-1, 10, "id,asc", null))
                .thenThrow(new IllegalArgumentException("Параметр page не може бути від'ємним"));

        mockMvc.perform(get("/api/sneakers/page").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Параметр page не може бути від'ємним"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/page"))
                .andExpect(jsonPath("$.details.parameter").isNotEmpty());
    }

    @Test
    void notFoundReturnsStructuredErrorBody() throws Exception {
        when(sneakerService.findById(404L)).thenThrow(new SneakerNotFoundException(404L));

        mockMvc.perform(get("/api/sneakers/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Кросівки з id=404 не знайдено"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/404"))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void updateUnknownIdReturnsStructured404ErrorBody() throws Exception {
        when(sneakerService.update(eq(404L), any(SneakerRequest.class)))
                .thenThrow(new SneakerNotFoundException(404L));

        mockMvc.perform(put("/api/sneakers/404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/404"))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void deleteUnknownIdReturnsStructured404ErrorBody() throws Exception {
        org.mockito.Mockito.doThrow(new SneakerNotFoundException(404L))
                .when(sneakerService).delete(404L);

        mockMvc.perform(delete("/api/sneakers/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/404"))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void unexpectedServiceFailureStillUsesTheSameErrorShape() throws Exception {
        when(sneakerService.findById(1L)).thenThrow(new IllegalStateException("secret internal detail"));

        mockMvc.perform(get("/api/sneakers/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Сталася внутрішня помилка сервера"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/1"))
                .andExpect(jsonPath("$.details").isEmpty())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("secret internal detail"))));
    }

    @Test
    void validationFailureReturnsStructured400ErrorBody() throws Exception {
        String invalidRequest = """
                {
                  "brand": " ",
                  "model": "Ultraboost Light",
                  "size": 42,
                  "price": 5299.00,
                  "color": "Чорний",
                  "category": "Бігові",
                  "waterproof": false
                }
                """;

        mockMvc.perform(post("/api/sneakers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Помилка валідації даних запиту"))
                .andExpect(jsonPath("$.path").value("/api/sneakers"))
                .andExpect(jsonPath("$.details.brand").value("Бренд є обов'язковим"));
    }

    @Test
    void malformedJsonReturnsStructured400ErrorBody() throws Exception {
        mockMvc.perform(post("/api/sneakers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brand\": }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Некоректний JSON або тип даних у тілі запиту"))
                .andExpect(jsonPath("$.path").value("/api/sneakers"))
                .andExpect(jsonPath("$.details.body").isNotEmpty());
    }

    @Test
    void invalidIdTypeReturnsStructured400ErrorBody() throws Exception {
        mockMvc.perform(get("/api/sneakers/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/not-a-number"))
                .andExpect(jsonPath("$.details.id").isNotEmpty());
    }

    private static SneakerRequest validRequest() {
        return new SneakerRequest("Adidas", "Ultraboost Light", 42,
                new BigDecimal("5299.00"), "Чорний / білий", "Унісекс", "Бігові",
                "Текстиль", "Демісезон", "Гума", false,
                "/images/adidas-ultraboost.svg", List.of("/images/adidas-ultraboost.svg"),
                "Легкі бігові кросівки.");
    }

    private static SneakerCardDto card(Long id) {
        return new SneakerCardDto(id, "Adidas", "Ultraboost Light", 42,
                new BigDecimal("5299.00"), "Чорний / білий", "Бігові",
                "/images/adidas-ultraboost.svg");
    }

    private static SneakerDetailDto details(Long id) {
        return new SneakerDetailDto(id, "Adidas", "Ultraboost Light", 42,
                new BigDecimal("5299.00"), "Чорний / білий", "Унісекс", "Бігові",
                "Текстиль", "Демісезон", "Гума", false,
                "/images/adidas-ultraboost.svg", List.of("/images/adidas-ultraboost.svg"),
                "Легкі бігові кросівки.");
    }
}
