package com.ua.sneakerstore.repository;

import com.ua.sneakerstore.domain.Sneaker;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/** Контракт сховища. Сервіс залежить від нього, а не від JPA чи PostgreSQL. */
public interface SneakerRepository {
    List<Sneaker> findAll();

    Optional<Sneaker> findById(Long id);

    List<Sneaker> findByCategory(String category);

    /** Повнотекстовий пошук за окремими словами з ранжуванням PostgreSQL. */
    List<Sneaker> search(String query);

    Page<Sneaker> findAll(Pageable pageable);

    Page<Sneaker> findByCategory(String category, Pageable pageable);

    Sneaker save(Sneaker sneaker);

    boolean deleteById(Long id);
}
