package com.example.demo.dishes;

import com.example.demo.products.ProductFlag;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "dishes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Dish {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "VARCHAR(36)")
    private String id;

    @Column(nullable = false, length = 200)
    private String name;

    @ElementCollection
    @CollectionTable(name = "dish_photos", joinColumns = @JoinColumn(name = "dish_id"))
    @Column(name = "photo_url")
    @Builder.Default
    private List<String> photos = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DishCategory category;

    @Column(nullable = false)
    private Double calories; // на порцию

    @Column(nullable = false)
    private Double protein; // на порцию

    @Column(nullable = false)
    private Double fat; // на порцию

    @Column(nullable = false)
    private Double carbs; // на порцию

    @Column(nullable = false)
    private Double portionSize; // грамм

    @OneToMany(mappedBy = "dish", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<DishComposition> composition = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "dish_flags", joinColumns = @JoinColumn(name = "dish_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "flag")
    @Builder.Default
    private Set<ProductFlag> flags = new HashSet<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    // Валидация БЖУ
    @PrePersist
    @PreUpdate
    private void validateMacros() {
        if (protein + fat + carbs > portionSize) {
            throw new IllegalArgumentException("Сумма БЖУ порции не может превышать размер порции");
        }
    }

    // Helper методы для управления композицией
    public void addComposition(DishComposition composition) {
        this.composition.add(composition);
        composition.setDish(this);
    }

    public void removeComposition(DishComposition composition) {
        this.composition.remove(composition);
        composition.setDish(null);
    }
}