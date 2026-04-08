package com.example.demo.dishes;

import com.example.demo.products.ProductFlag;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.util.List;
import java.util.Set;

@Builder(toBuilder = true)
public record DishUpdateDTO(
        @Size(min = 2, max = 200, message = "Название должно быть от 2 до 200 символов")
        String name,

        DishCategory category,

        @Min(value = 0, message = "Калорийность не может быть отрицательной")
        Double calories,

        @Min(value = 0, message = "Белки не могут быть отрицательными")
        Double protein,

        @Min(value = 0, message = "Жиры не могут быть отрицательными")
        Double fat,

        @Min(value = 0, message = "Углеводы не могут быть отрицательными")
        Double carbs,

        @Min(value = 1, message = "Размер порции должен быть больше 0")
        Double portionSize,

        List<DishCompositionDTO> composition,

        Set<ProductFlag> flags
) {}
