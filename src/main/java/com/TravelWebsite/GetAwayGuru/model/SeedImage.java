package com.TravelWebsite.GetAwayGuru.model;

import jakarta.persistence.*;

/** Original image inventory; package photos remain compatible with the existing API. */
@Entity
@Table(name = "travel_seed_images")
public class SeedImage {
    @Id
    @Column(length = 500)
    public String path;

    @Column(nullable = false, length = 100)
    public String contentType;

    @Column(nullable = false)
    public byte[] imageData;

    protected SeedImage() {}

    public SeedImage(String path, String contentType, byte[] imageData) {
        this.path = path;
        this.contentType = contentType;
        this.imageData = imageData;
    }
}
