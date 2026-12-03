package com.ua.sneakerstore.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data репозиторій, який працює безпосередньо з PostgreSQL. */
public interface SneakerJpaRepository extends JpaRepository<SneakerEntity, Long> {

    List<SneakerEntity> findAllByCategoryIgnoreCase(String category, Sort sort);

    Page<SneakerEntity> findAllByCategoryIgnoreCase(String category, Pageable pageable);
}
