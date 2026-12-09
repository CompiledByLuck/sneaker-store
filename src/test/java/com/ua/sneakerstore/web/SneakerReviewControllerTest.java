package com.ua.sneakerstore.web;

import com.ua.sneakerstore.exception.SneakerNotFoundException;
import com.ua.sneakerstore.exception.SneakerReviewNotFoundException;
import com.ua.sneakerstore.service.SneakerReviewService;
import com.ua.sneakerstore.web.dto.SneakerReviewDto;
import com.ua.sneakerstore.web.dto.SneakerReviewRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SneakerReviewController.class)
class SneakerReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SneakerReviewService reviewService;

    @Test
    void createReviewReturns201AndDocumentDto() throws Exception {
        when(reviewService.create(eq(1L), any(SneakerReviewRequest.class)))
                .thenReturn(reviewDto("review-1", 1L));

        mockMvc.perform(post("/api/sneakers/1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"author":"Olena","rating":5,"comment":"Дуже зручні кросівки"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("review-1"))
                .andExpect(jsonPath("$.sneakerId").value(1))
                .andExpect(jsonPath("$.rating").value(5));
    }

    @Test
    void listReviewsReturnsDocumentsForSneaker() throws Exception {
        when(reviewService.findAll(1L)).thenReturn(List.of(reviewDto("review-1", 1L)));

        mockMvc.perform(get("/api/sneakers/1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("review-1"))
                .andExpect(jsonPath("$[0].author").value("Olena"));
    }

    @Test
    void deleteReviewReturns204() throws Exception {
        doNothing().when(reviewService).delete(1L, "review-1");

        mockMvc.perform(delete("/api/sneakers/1/reviews/review-1"))
                .andExpect(status().isNoContent());

        verify(reviewService).delete(1L, "review-1");
    }

    @Test
    void missingPostgresSneakerReturnsStructured404() throws Exception {
        when(reviewService.findAll(404L)).thenThrow(new SneakerNotFoundException(404L));

        mockMvc.perform(get("/api/sneakers/404/reviews"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/sneakers/404/reviews"));
    }

    @Test
    void missingReviewReturnsStructured404() throws Exception {
        doThrow(new SneakerReviewNotFoundException("missing"))
                .when(reviewService).delete(1L, "missing");

        mockMvc.perform(delete("/api/sneakers/1/reviews/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/sneakers/1/reviews/missing"));
    }

    @Test
    void invalidReviewRequestReturnsStructured400() throws Exception {
        mockMvc.perform(post("/api/sneakers/1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"author":" ","rating":7,"comment":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.details.author").isNotEmpty())
                .andExpect(jsonPath("$.details.rating").isNotEmpty())
                .andExpect(jsonPath("$.details.comment").isNotEmpty());
    }

    private static SneakerReviewDto reviewDto(String id, Long sneakerId) {
        return new SneakerReviewDto(id, sneakerId, "Olena", 5,
                "Дуже зручні кросівки", Instant.parse("2026-01-01T10:00:00Z"));
    }
}
