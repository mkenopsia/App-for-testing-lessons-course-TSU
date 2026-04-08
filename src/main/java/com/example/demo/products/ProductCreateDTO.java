package com.example.demo.products;

import jakarta.validation.constraints.*;
import lombok.Builder;

import java.util.Set;

@Builder(toBuilder = true)
public record ProductCreateDTO(
        @NotBlank(message = "Название обязательно")
        @Size(min = 2, max = 200, message = "Название должно быть от 2 до 200 символов")
        String name,

        @NotNull(message = "Категория обязательна")
        ProductCategory category,

        @NotNull(message = "Необходимость готовки обязательна")
        CookingRequirement cooking,

        @NotNull(message = "Калорийность обязательна")
        @Min(value = 0, message = "Калорийность не может быть отрицательной")
        Double calories,

        @NotNull(message = "Белки обязательны")
        @Min(value = 0, message = "Белки не могут быть отрицательными")
        @Max(value = 100, message = "Белки не могут превышать 100г")
        Double protein,

        @NotNull(message = "Жиры обязательны")
        @Min(value = 0, message = "Жиры не могут быть отрицательными")
        @Max(value = 100, message = "Жиры не могут превышать 100г")
        Double fat,

        @NotNull(message = "Углеводы обязательны")
        @Min(value = 0, message = "Углеводы не могут быть отрицательными")
        @Max(value = 100, message = "Углеводы не могут превышать 100г")
        Double carbs,

        @Size(max = 1000, message = "Описание не может превышать 1000 символов")
        String description,

        Set<ProductFlag> flags
) {
    public Product toEntity() {
        return Product.builder()
                .name(name)
                .category(category)
                .cooking(cooking)
                .calories(calories)
                .protein(protein)
                .fat(fat)
                .carbs(carbs)
                .description(description)
                .flags(flags != null ? flags : Set.of())
                .build();
    }
}