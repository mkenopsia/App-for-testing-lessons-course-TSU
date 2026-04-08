package com.example.demo.products;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.util.Set;

@Builder(toBuilder = true)
public record ProductUpdateDTO(
        @Size(min = 2, max = 200, message = "Название должно быть от 2 до 200 символов")
        String name,

        ProductCategory category,

        CookingRequirement cooking,

        @Min(value = 0, message = "Калорийность не может быть отрицательной")
        Double calories,

        @Min(value = 0, message = "Белки не могут быть отрицательными")
        @Max(value = 100, message = "Белки не могут превышать 100г")
        Double protein,

        @Min(value = 0, message = "Жиры не могут быть отрицательными")
        @Max(value = 100, message = "Жиры не могут превышать 100г")
        Double fat,

        @Min(value = 0, message = "Углеводы не могут быть отрицательными")
        @Max(value = 100, message = "Углеводы не могут превышать 100г")
        Double carbs,

        @Size(max = 1000, message = "Описание не может превышать 1000 символов")
        String description,

        Set<ProductFlag> flags
) {}
