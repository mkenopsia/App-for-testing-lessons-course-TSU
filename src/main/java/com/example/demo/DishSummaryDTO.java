package com.example.demo;

public record DishSummaryDTO(
        String id,
        String name
) {
    public static DishSummaryDTO fromEntity(Object dish) {
        // Каст к Dish entity (нужно импортировать Dish класс)
        // return new DishSummaryDTO(((Dish) dish).getId(), ((Dish) dish).getName());
        throw new UnsupportedOperationException("Требуется реализация");
    }
}
