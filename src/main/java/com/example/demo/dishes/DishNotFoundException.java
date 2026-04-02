package com.example.demo.dishes;

public class DishNotFoundException extends RuntimeException {
    public DishNotFoundException(String id) {
        super("Блюдо не найдено: " + id);
    }
}
