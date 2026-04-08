package com.example.demo.products;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum CookingRequirement {
    READY_TO_EAT("Готовый к употреблению"),
    SEMI_FINISHED("Полуфабрикат"),
    REQUIRES_COOKING("Требует приготовления");

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CookingRequirement fromValue(final String value) {
        for (CookingRequirement field : CookingRequirement.values()) {
            if (field.displayName.equals(value)) {
                return field;
            }
        }
        return null;
    }

    @JsonValue
    private final String displayName;

    CookingRequirement(String displayName) {
        this.displayName = displayName;
    }

}
