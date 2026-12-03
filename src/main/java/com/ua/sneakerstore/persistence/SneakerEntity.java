package com.ua.sneakerstore.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** JPA-представлення Sneaker. Доменна модель не залежить від JPA. */
@Entity
@Table(name = "sneakers")
public class SneakerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String brand;

    @Column(nullable = false, length = 150)
    private String model;

    @Column(nullable = false)
    private Integer size;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, length = 100)
    private String color;

    @Column(length = 40)
    private String gender;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(length = 120)
    private String material;

    @Column(length = 80)
    private String season;

    @Column(name = "sole_material", length = 120)
    private String soleMaterial;

    @Column(nullable = false)
    private Boolean waterproof;

    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    @Column(name = "images", columnDefinition = "TEXT")
    private String imagesJson;

    @Column(columnDefinition = "TEXT")
    private String description;

    public SneakerEntity() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Integer getSize() { return size; }
    public void setSize(Integer size) { this.size = size; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public String getSoleMaterial() { return soleMaterial; }
    public void setSoleMaterial(String soleMaterial) { this.soleMaterial = soleMaterial; }
    public Boolean getWaterproof() { return waterproof; }
    public void setWaterproof(Boolean waterproof) { this.waterproof = waterproof; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public String getImagesJson() { return imagesJson; }
    public void setImagesJson(String imagesJson) { this.imagesJson = imagesJson; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
