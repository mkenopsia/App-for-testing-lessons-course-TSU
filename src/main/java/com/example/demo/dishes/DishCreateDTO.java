package com.example.demo.dishes;

import com.example.demo.products.Product;
import com.example.demo.products.ProductFlag;
import jakarta.validation.constraints.*;
import lombok.Builder;

import java.util.List;
import java.util.Set;

@Builder(toBuilder = true)
public record DishCreateDTO(
        @NotBlank(message = "Название обязательно")
        @Size(min = 2, max = 200, message = "Название должно быть от 2 до 200 символов")
        String name,

        @NotNull(message = "Категория обязательна")
        DishCategory category,

        @NotNull(message = "Калорийность обязательна")
        @Min(value = 0, message = "Калорийность не может быть отрицательной")
        Double calories,

        @NotNull(message = "Белки обязательны")
        @Min(value = 0, message = "Белки не могут быть отрицательными")
        Double protein,

        @NotNull(message = "Жиры обязательны")
        @Min(value = 0, message = "Жиры не могут быть отрицательными")
        Double fat,

        @NotNull(message = "Углеводы обязательны")
        @Min(value = 0, message = "Углеводы не могут быть отрицательными")
        Double carbs,

        @NotNull(message = "Размер порции обязателен")
        @Min(value = 0, message = "Размер порции не может быть отрицательными")
        Double portionSize,

        @NotEmpty(message = "Состав блюда не может быть пустым")
        @Size(min = 1, message = "Добавьте хотя бы один продукт в состав")
        List<DishCompositionDTO> composition,

        Set<ProductFlag> flags
) {
    public Dish toEntity(List<Product> products) {
        Dish dish = Dish.builder()
                .name(name)
                .category(category)
                .calories(calories)
                .protein(protein)
                .fat(fat)
                .carbs(carbs)
                .portionSize(portionSize)
                .flags(flags != null ? flags : Set.of())
                .build();

        // Создаём композицию
        for (int i = 0; i < composition.size(); i++) {
            DishCompositionDTO comp = composition.get(i);
            Product product = products.get(i);

            DishComposition dishComp = DishComposition.builder()
                    .product(product)
                    .amount(comp.amount())
                    .dish(dish)
                    .build();

            dish.addComposition(dishComp);
        }

        return dish;
    }
}
