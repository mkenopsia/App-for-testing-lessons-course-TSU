package com.example.demo.products;

import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

public record ProductListQueryParams(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String cooking,
        @RequestParam(required = false) List<String> flags,
        @RequestParam(defaultValue = "name") String sort,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
) {}
