package com.example.demo.products;

import com.example.demo.dishes.Dish;

import java.util.List;
import java.util.stream.Collectors;

public class ProductInUseException extends RuntimeException {
    public ProductInUseException(String productId, List<Dish> dishes) {
        super("Нельзя удалить продукт. Он используется в блюдах: " +
                dishes.stream()
                        .map(Dish::getName)
                        .collect(Collectors.joining(", ")));
    }
}
