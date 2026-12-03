package com.ua.sneakerstore.persistence;

import com.ua.sneakerstore.domain.Sneaker;
import com.ua.sneakerstore.repository.SneakerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Адаптер між доменним контрактом SneakerRepository та Spring Data JPA. */
@Repository
public class PostgresSneakerRepository implements SneakerRepository {

    private final SneakerJpaRepository jpaRepository;

    public PostgresSneakerRepository(SneakerJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Sneaker> findAll() {
        return jpaRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Sneaker> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Sneaker> findByCategory(String category) {
        return jpaRepository.findAllByCategoryIgnoreCase(category, Sort.by(Sort.Direction.ASC, "id"))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public List<Sneaker> search(String query) {
        return jpaRepository.searchFullText(query).stream().map(this::toDomain).toList();
    }

    @Override
    public Page<Sneaker> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable).map(this::toDomain);
    }

    @Override
    public Page<Sneaker> findByCategory(String category, Pageable pageable) {
        return jpaRepository.findAllByCategoryIgnoreCase(category, pageable).map(this::toDomain);
    }

    @Override
    public Sneaker save(Sneaker sneaker) {
        SneakerEntity entity = toEntity(sneaker);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public boolean deleteById(Long id) {
        Optional<SneakerEntity> existing = jpaRepository.findById(id);
        if (existing.isEmpty()) {
            return false;
        }
        jpaRepository.delete(existing.get());
        return true;
    }

    private Sneaker toDomain(SneakerEntity entity) {
        return new Sneaker(
                entity.getId(), entity.getBrand(), entity.getModel(), entity.getSize(), entity.getPrice(),
                entity.getColor(), entity.getGender(), entity.getCategory(), entity.getMaterial(),
                entity.getSeason(), entity.getSoleMaterial(), entity.getWaterproof(), entity.getCoverUrl(),
                StringListJsonConverter.fromJson(entity.getImagesJson()), entity.getDescription()
        );
    }

    private SneakerEntity toEntity(Sneaker sneaker) {
        SneakerEntity entity = new SneakerEntity();
        entity.setId(sneaker.id());
        entity.setBrand(sneaker.brand());
        entity.setModel(sneaker.model());
        entity.setSize(sneaker.size());
        entity.setPrice(sneaker.price());
        entity.setColor(sneaker.color());
        entity.setGender(sneaker.gender());
        entity.setCategory(sneaker.category());
        entity.setMaterial(sneaker.material());
        entity.setSeason(sneaker.season());
        entity.setSoleMaterial(sneaker.soleMaterial());
        entity.setWaterproof(sneaker.waterproof());
        entity.setCoverUrl(sneaker.coverUrl());
        entity.setImagesJson(StringListJsonConverter.toJson(sneaker.images()));
        entity.setDescription(sneaker.description());
        return entity;
    }
}
