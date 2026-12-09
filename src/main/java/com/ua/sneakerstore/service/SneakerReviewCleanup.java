package com.ua.sneakerstore.service;

/** Порт для видалення документів-відгуків під час видалення основної сутності. */
public interface SneakerReviewCleanup {
    void deleteAllForSneaker(Long sneakerId);
}
