package com.example.demo.utils;

import org.junit.jupiter.params.provider.Arguments;
import java.util.stream.Stream;

/**
 * Генератор тестовых данных
 */
public class TestDataGenerator {

    private TestDataGenerator() {}

    public static Stream<Arguments> provideProductNames() {
        return Stream.of(
                Arguments.of("Пустое название", "", false),
                Arguments.of("Один символ", "А", false),
                Arguments.of("Минимальное валидное", "АБ", true),
                Arguments.of("Нормальное название", "Куриная грудка", true),
                Arguments.of("Длинное валидное (200 симв.)", "О".repeat(200), true)
        );
    }

    public static Stream<Arguments> provideProductMacros() {
        return Stream.of(
                Arguments.of("Все нули", 0.0, 0.0, 0.0, 0.0, true),
                Arguments.of("Минимальные положительные", 0.1, 0.1, 0.1, 0.1, true),
                Arguments.of("Средние значения", 200.0, 10.0, 5.0, 30.0, true),
                Arguments.of("Сумма БЖУ = 100 (граница)", 500.0, 33.0, 33.0, 34.0, true),
                Arguments.of("Сумма БЖУ = 100.1 (превышение)", 500.0, 34.0, 33.0, 34.0, false),
                Arguments.of("Белки = 100 (макс)", 400.0, 100.0, 0.0, 0.0, true),
                Arguments.of("Жиры = 100 (макс)", 900.0, 0.0, 100.0, 0.0, true),
                Arguments.of("Углеводы = 100 (макс)", 400.0, 0.0, 0.0, 100.0, true)
        );
    }

    public static Stream<Arguments> provideDishMacros() {
        return Stream.of(
                //Валидные
                Arguments.of("Порция 100г, БЖУ=100 (граница)", 100.0, 33.0, 33.0, 34.0, true),
                Arguments.of("Порция 300г, БЖУ=180", 300.0, 60.0, 30.0, 90.0, true),
                Arguments.of("Порция 500г, БЖУ=500 (граница)", 500.0, 150.0, 150.0, 200.0, true),

                // Невалидные
                Arguments.of("Порция 100г, БЖУ=101 (превышение)", 100.0, 34.0, 33.0, 34.0, false),
                Arguments.of("Порция 300г, БЖУ=301", 300.0, 100.0, 100.0, 101.0, false),
                Arguments.of("Порция 500г, БЖУ=501 (превышение)", 500.0, 151.0, 150.0, 200.0, false)
        );
    }

    public static Stream<String> provideValidProductCategories() {
        return Stream.of("Замороженный", "Мясной", "Овощи", "Зелень", "Специи", "Крупы", "Консервы", "Жидкость", "Сладости");
    }

    public static Stream<String> provideValidDishCategories() {
        return Stream.of("Десерт", "Первое", "Второе", "Напиток", "Салат", "Суп", "Перекус");
    }
}