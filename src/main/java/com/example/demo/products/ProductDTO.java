package com.example.demo.products;

import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Builder(toBuilder = true)
public record ProductDTO(
        String id,
        String name,
        List<String> photos,
        String category,
        String cooking,
        Double calories,
        Double protein,
        Double fat,
        Double carbs,
        String description,
        Set<String> flags,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductDTO fromEntity(Product product) {
        return new ProductDTO(
                product.getId(),
                product.getName(),
                product.getPhotos(),
                product.getCategory().getDisplayName(),
                product.getCooking().getDisplayName(),
                product.getCalories(),
                product.getProtein(),
                product.getFat(),
                product.getCarbs(),
                product.getDescription(),
                product.getFlags().stream().map(ProductFlag::getDisplayName).collect(Collectors.toSet()),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}