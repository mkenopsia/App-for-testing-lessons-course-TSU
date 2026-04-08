package com.example.demo.dishes;

import com.example.demo.products.ProductFlag;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Builder(toBuilder = true)
public record DishDTO(
        String id,
        String name,
        List<String> photos,
        String category,
        Double calories,
        Double protein,
        Double fat,
        Double carbs,
        Double portionSize,
        List<DishCompositionDTO> composition,
        Set<String> flags,
        Instant createdAt,
        Instant updatedAt
) {
    public static DishDTO fromEntity(Dish dish) {
        List<DishCompositionDTO> composition = dish.getComposition().stream()
                .map(c -> new DishCompositionDTO(
                        c.getProduct().getId(),
                        c.getAmount()
                ))
                .toList();

        return new DishDTO(
                dish.getId(),
                dish.getName(),
                dish.getPhotos(),
                dish.getCategory().getDisplayName(),
                dish.getCalories(),
                dish.getProtein(),
                dish.getFat(),
                dish.getCarbs(),
                dish.getPortionSize(),
                composition,
                dish.getFlags().stream().map(ProductFlag::getDisplayName).collect(Collectors.toSet()),
                dish.getCreatedAt(),
                dish.getUpdatedAt()
        );
    }
}