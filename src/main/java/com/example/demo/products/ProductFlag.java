package com.example.demo.products;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum ProductFlag {
    VEGAN("Веган"),
    GLUTEN_FREE("Без глютена"),
    SUGAR_FREE("Без сахара");

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ProductFlag fromValue(final String value) {
        for (ProductFlag field : ProductFlag.values()) {
            if (field.displayName.equals(value)) {
                return field;
            }
        }
        return null;
    }

    @JsonValue
    private final String displayName;

    ProductFlag(String displayName) {
        this.displayName = displayName;
    }

}