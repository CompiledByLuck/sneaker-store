package com.ua.sneakerstore.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Документ користувацького відгуку в MongoDB.
 * sneakerId — звичайне поле-зв'язок на запис PostgreSQL, не зовнішній ключ і не @DBRef.
 */
@Document(collection = "sneaker_reviews")
public class SneakerReviewDocument {

    @Id
    private String id;
    private Long sneakerId;
    private String author;
    private Integer rating;
    private String comment;
    private Instant createdAt;

    public SneakerReviewDocument() {
    }

    public SneakerReviewDocument(String id, Long sneakerId, String author,
                                 Integer rating, String comment, Instant createdAt) {
        this.id = id;
        this.sneakerId = sneakerId;
        this.author = author;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getSneakerId() {
        return sneakerId;
    }

    public void setSneakerId(Long sneakerId) {
        this.sneakerId = sneakerId;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
