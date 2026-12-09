package com.ua.sneakerstore.exception;

public class SneakerReviewNotFoundException extends RuntimeException {

    public SneakerReviewNotFoundException(String reviewId) {
        super("Відгук з id=" + reviewId + " не знайдено для вказаних кросівок");
    }
}
