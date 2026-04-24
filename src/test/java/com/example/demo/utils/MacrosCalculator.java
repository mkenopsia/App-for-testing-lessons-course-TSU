package com.example.demo.utils;

import lombok.Value;

/**
 * Вспомогательный класс для расчёта КБЖУ по той же логике, что и бекенд.
 * Используется в тестах для динамической проверки авто-расчёта.
 */
public class MacrosCalculator {

    private MacrosCalculator() {}

    /**
     * DTO для хранения рассчитанных макронутриентов
     */
    public record CalculatedMacros (
        double calories,
        double protein,
        double fat,
        double carbs
    ) {}

    /**
     * DTO для состава блюда (аналогично бекенду)
     */
    public record CompositionItem (
        String productId,
        double amount,
        double calories,
        double protein,
        double fat,
        double carbs
    ) {}

    /**
     * Автоматический расчёт КБЖУ на основе состава
     * <p>Логика идентична {@code DishService.calculateMacros()}
     */
    public static CalculatedMacros calculateMacros(CompositionItem... items) {
        double totalCal = 0, totalPro = 0, totalFat = 0, totalCarb = 0;

        for (CompositionItem item : items) {
            // 🔥 Та же формула, что на бекенде: factor = amount / 100
            double factor = item.amount / 100.0;
            totalCal += item.calories * factor;
            totalPro += item.protein * factor;
            totalFat += item.fat * factor;
            totalCarb += item.carbs * factor;
        }

        return new CalculatedMacros(totalCal, totalPro, totalFat, totalCarb);
    }

    /**
     * Утилита для форматирования ожидаемого значения с допуском ±0.1
     */
    public static String formatWithTolerance(double value) {
        // Для регекса: допускаем ±0.1 из-за округления на фронтенде
        return String.format("%.1f", value);
    }
}