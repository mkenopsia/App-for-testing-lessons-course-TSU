package com.example.demo.dishes;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DishCompositionDTO(
        @NotBlank(message = "ID продукта обязателен")
        String productId,

        @NotNull(message = "Количество обязательно")
        @Min(value = 0, message = "Количество не может быть отрицательным")
        Double amount
) {}