package com.example.demo.dishes;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum DishCategory {
    DESSERT("Десерт"),
    FIRST_COURSE("Первое"),
    SECOND_COURSE("Второе"),
    DRINK("Напиток"),
    SALAD("Салат"),
    SOUP("Суп"),
    SNACK("Перекус");

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static DishCategory fromValue(final String value) {
        for (DishCategory field : DishCategory.values()) {
            if (field.displayName.equals(value)) {
                return field;
            }
        }
        return null;
    }

    @JsonValue
    private final String displayName;

    DishCategory(String displayName) {
        this.displayName = displayName;
    }

}
