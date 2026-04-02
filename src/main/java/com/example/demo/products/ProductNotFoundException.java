package com.example.demo.products;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(String id) {
        super("Продукт не найден: " + id);
    }
}
