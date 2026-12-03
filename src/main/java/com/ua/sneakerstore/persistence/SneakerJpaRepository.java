package com.ua.sneakerstore.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Spring Data репозиторій, який працює безпосередньо з PostgreSQL. */
public interface SneakerJpaRepository extends JpaRepository<SneakerEntity, Long> {

    List<SneakerEntity> findAllByCategoryIgnoreCase(String category, Sort sort);

    Page<SneakerEntity> findAllByCategoryIgnoreCase(String category, Pageable pageable);

    /**
     * PostgreSQL full-text search: plainto_tsquery поєднує введені слова через AND,
     * а ts_rank сортує результати за релевантністю. GIN-індекс використовується
     * для умови @@ над search_vector.
     */
    @Transactional(readOnly = true)
    @Query(value = """
            SELECT s.*
            FROM sneakers s
            WHERE s.search_vector @@ plainto_tsquery('simple', :query)
            ORDER BY ts_rank(s.search_vector, plainto_tsquery('simple', :query)) DESC, s.id ASC
            """, nativeQuery = true)
    List<SneakerEntity> searchFullText(@Param("query") String query);
}
