package com.luxeretail.category.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Lower-case copy of the name, so the database itself rejects "Watches" and "watches". */
    @Column(name = "name_key", nullable = false, unique = true, length = 200)
    private String nameKey;

    @Column(length = 500)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Category() {
        // Required by JPA
    }

    public Category(String name, String description, LocalDateTime createdAt) {
        this.createdAt = createdAt;
        update(name, description);
    }

    public void update(String newName, String newDescription) {
        this.name = newName;
        this.nameKey = keyOf(newName);
        this.description = newDescription;
    }

    public static String keyOf(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
