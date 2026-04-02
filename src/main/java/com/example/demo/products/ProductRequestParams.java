package com.example.demo.products;

import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

public record ProductRequestParams(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) ProductCategory category,
        @RequestParam(required = false) CookingRequirement cooking,
        @RequestParam(required = false) List<ProductFlag> flags,
        @RequestParam(defaultValue = "name") String sort,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
) {
}
