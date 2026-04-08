package com.example.demo.dishes;

import com.example.demo.products.Product;
import com.example.demo.products.ProductNotFoundException;
import com.example.demo.products.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@DisplayName("Тесты сервиса блюд")
@ExtendWith(MockitoExtension.class)
class DishServiceTest {

    @Mock
    private ProductRepository productRepository;
    private DishService dishService;

    @BeforeEach
    void setUp() {
        dishService = new DishService(null, productRepository, null);
    }

    @Test
    @DisplayName("Пустой список -> нулевые значения")
    void calculateMacros_emptyList_returnsZeroMacros() {
        List<DishCompositionDTO> emptyComposition = Collections.emptyList();
        DishService.CalculatedMacros result = dishService.calculateMacros(emptyComposition);

        assertAll("Все макросы равны нулю",
                () -> assertEquals(0.0, result.calories()),
                () -> assertEquals(0.0, result.protein()),
                () -> assertEquals(0.0, result.fat()),
                () -> assertEquals(0.0, result.carbs())
        );
    }

    /**
     * Проверка корректности расчёта для одного продукта с разными значениями amount
     * Используются классы эквивалентности:
     * - положительное целое (150.0)
     * - положительное дробное (33.33)
     * - ноль (0.0)
     * - очень маленькое положительное (1e-10)
     * - очень большое (1e10)
     */
    @ParameterizedTest(name = "amount = {0} -> calories = {1}, protein = {2}, fat = {3}, carbs = {4}")
    @CsvSource({
            "150.0,  300.0,  15.0,  7.5,  45.0",
            "33.33,  66.66,  3.333, 1.6665, 9.999",
            "0.0,    0.0,    0.0,   0.0,    0.0",
            "1e-10,  2e-10,  1e-11, 5e-12,  3e-10",
            "1e10,   2e10,   1e9,   5e8,    3e9"
    })
    void calculateMacros_singleProduct_parametrized(double amount,
                                                    double expectedCal,
                                                    double expectedPro,
                                                    double expectedFat,
                                                    double expectedCarb) {
        // Arrange
        String productId = "prod-001";
        Product product = new Product();
        product.setId(productId);
        product.setCalories(200.0);
        product.setProtein(10.0);
        product.setFat(5.0);
        product.setCarbs(30.0);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        List<DishCompositionDTO> composition = List.of(new DishCompositionDTO(productId, amount));

        // Act
        DishService.CalculatedMacros result = dishService.calculateMacros(composition);

        // Assert
        assertAll("Проверка макросов для amount = " + amount,
                () -> assertEquals(expectedCal, result.calories(), 1e-9),
                () -> assertEquals(expectedPro, result.protein(), 1e-9),
                () -> assertEquals(expectedFat, result.fat(), 1e-9),
                () -> assertEquals(expectedCarb, result.carbs(), 1e-9)
        );
    }

    @Test
    @DisplayName("Корректный расчёт для нескольких продуктов")
    void calculateMacros_multipleProducts_calculatesSum() {
        // Arrange
        Product product1 = new Product();
        product1.setId("prod-001");
        product1.setCalories(100.0);
        product1.setProtein(5.0);
        product1.setFat(2.0);
        product1.setCarbs(20.0);

        Product product2 = new Product();
        product2.setId("prod-002");
        product2.setCalories(300.0);
        product2.setProtein(15.0);
        product2.setFat(10.0);
        product2.setCarbs(40.0);

        when(productRepository.findById("prod-001")).thenReturn(Optional.of(product1));
        when(productRepository.findById("prod-002")).thenReturn(Optional.of(product2));

        List<DishCompositionDTO> composition = List.of(
                new DishCompositionDTO("prod-001", 100.0),
                new DishCompositionDTO("prod-002", 50.0)
        );


        // Act
        DishService.CalculatedMacros result = dishService.calculateMacros(composition);

        double expectedCal = 100.0 + 300.0 * 0.5;
        double expectedPro = 5.0 + 15.0 * 0.5;
        double expectedFat = 2.0 + 10.0 * 0.5;
        double expectedCarb = 20.0 + 40.0 * 0.5;

        // Assert
        assertAll("Проверка суммы макросов",
                () -> assertEquals(expectedCal, result.calories()),
                () -> assertEquals(expectedPro, result.protein()),
                () -> assertEquals(expectedFat, result.fat()),
                () -> assertEquals(expectedCarb, result.carbs())
        );
    }

    /**
     * Поиск продукта по несуществующему ID -> ошибка
     */
    @ParameterizedTest(name = "Несуществующий ID = {0}")
    @CsvSource({"non-existent-id"})
    void calculateMacros_productNotFound_throwsException(String invalidProductId) {
        List<DishCompositionDTO> composition = List.of(
                new DishCompositionDTO(invalidProductId, 100.0)
        );

        when(productRepository.findById(invalidProductId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dishService.calculateMacros(composition))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("Продукт не найден");
    }

    @Test
    @DisplayName("При наличии несуществующего продукта исключение выбрасывается, даже если есть корректные")
    void calculateMacros_mixedWithInvalid_throwsException() {
        // Arrange
        String validId = "prod-001";
        String invalidId = "bad-id";

        Product validProduct = new Product();
        validProduct.setId(validId);
        validProduct.setCalories(100.0);
        validProduct.setProtein(5.0);
        validProduct.setFat(2.0);
        validProduct.setCarbs(20.0);

        when(productRepository.findById(validId)).thenReturn(Optional.of(validProduct));
        when(productRepository.findById(invalidId)).thenReturn(Optional.empty());

        List<DishCompositionDTO> composition = List.of(
                new DishCompositionDTO(validId, 50.0),
                new DishCompositionDTO(invalidId, 30.0)
        );

        // Act & Assert
        assertThatThrownBy(() -> dishService.calculateMacros(composition))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("Продукт не найден");
    }

    /**
     * Тесты на граничных значениях
     */
    @ParameterizedTest(name = "amount = {0} (граничное значение)")
    @MethodSource("realisticBoundaryValues")
    void calculateMacros_boundaryValues_realistic(double amount,
                                                  double expectedCal,
                                                  double expectedPro,
                                                  double expectedFat,
                                                  double expectedCarb) {
        // Arrange
        String productId = "prod-001";
        Product product = new Product();
        product.setId(productId);
        product.setCalories(2.0);
        product.setProtein(0.1);
        product.setFat(0.05);
        product.setCarbs(0.3);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        List<DishCompositionDTO> composition = List.of(new DishCompositionDTO(productId, amount));

        // Act
        DishService.CalculatedMacros result = dishService.calculateMacros(composition);

        // Assert
        double delta = 1e-12;
        assertAll("Граничные значения",
                () -> assertEquals(expectedCal, result.calories(), delta),
                () -> assertEquals(expectedPro, result.protein(), delta),
                () -> assertEquals(expectedFat, result.fat(), delta),
                () -> assertEquals(expectedCarb, result.carbs(), delta)
        );
    }

    private static Stream<Arguments> realisticBoundaryValues() {
        return Stream.of(
                Arguments.of(0.0, 0.0, 0.0, 0.0, 0.0),
                Arguments.of(0.001, 2.0E-5, 1.0E-6, 5.0E-7, 3.0E-6),
                Arguments.of(1_000_000.0, 20_000.0, 1_000.0, 500.0, 3_000.0)
        );
    }
}