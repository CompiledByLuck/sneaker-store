package com.ua.sneakerstore.web;

import com.ua.sneakerstore.service.SneakerReviewService;
import com.ua.sneakerstore.web.dto.SneakerReviewDto;
import com.ua.sneakerstore.web.dto.SneakerReviewRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sneakers/{sneakerId}/reviews")
public class SneakerReviewController {

    private final SneakerReviewService reviewService;

    public SneakerReviewController(SneakerReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SneakerReviewDto create(@PathVariable Long sneakerId,
                                   @Valid @RequestBody SneakerReviewRequest request) {
        return reviewService.create(sneakerId, request);
    }

    @GetMapping
    public List<SneakerReviewDto> list(@PathVariable Long sneakerId) {
        return reviewService.findAll(sneakerId);
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Void> delete(@PathVariable Long sneakerId, @PathVariable String reviewId) {
        reviewService.delete(sneakerId, reviewId);
        return ResponseEntity.noContent().build();
    }
}
