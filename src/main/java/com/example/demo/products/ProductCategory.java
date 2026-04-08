package com.example.demo.products;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum ProductCategory {
    FROZEN("Замороженный"),
    MEAT("Мясной"),
    VEGETABLES("Овощи"),
    GREENS("Зелень"),
    SPICES("Специи"),
    CEREALS("Крупы"),
    CANNED("Консервы"),
    LIQUID("Жидкость"),
    SWEETS("Сладости");

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ProductCategory fromValue(final String value) {
        for (ProductCategory field : ProductCategory.values()) {
            if (field.displayName.equals(value)) {
                return field;
            }
        }
        return null;
    }

    @JsonValue
    private final String displayName;

    ProductCategory(String displayName) {
        this.displayName = displayName;
    }

}