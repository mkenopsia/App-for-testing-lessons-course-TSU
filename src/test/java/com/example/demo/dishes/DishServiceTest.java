package com.example.demo.dishes;

import com.example.demo.products.Product;
import com.example.demo.products.ProductNotFoundException;
import com.example.demo.products.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
        // Arrange
        List<DishCompositionDTO> emptyComposition = Collections.emptyList();

        // Act
        DishService.CalculatedMacros result = dishService.calculateMacros(emptyComposition);

        // Assert
        assertEquals(0.0, result.calories());
        assertEquals(0.0, result.protein());
        assertEquals(0.0, result.fat());
        assertEquals(0.0, result.carbs());
    }

    @Test
    @DisplayName("Корректный расчёт для одного продукта")
    void calculateMacros_singleProduct_calculatesCorrectly() {
        // Arrange
        String productId = "prod-001";
        double amount = 150.0;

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
        double factor = amount / 100;
        double assertCalories = product.getCalories() * factor;
        double assertProtein = product.getProtein() * factor;
        double assertCarbs = product.getCarbs() * factor;
        double assertFat = product.getFat() * factor;
        assertEquals(assertCalories, result.calories());
        assertEquals(assertProtein, result.protein());
        assertEquals(assertCarbs, result.carbs());
        assertEquals(assertFat, result.fat());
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

        double amount1 = 100.0;
        double amount2 = 50.0;

        when(productRepository.findById("prod-001")).thenReturn(Optional.of(product1));
        when(productRepository.findById("prod-002")).thenReturn(Optional.of(product2));


        List<DishCompositionDTO> composition = List.of(
                new DishCompositionDTO("prod-001", 100.0),
                new DishCompositionDTO("prod-002", 50.0)
        );

        // Act
        DishService.CalculatedMacros result = dishService.calculateMacros(composition);

        // Assert
        double factor1 = amount1 / 100;
        double factor2 = amount2 / 100;
        double assertCalories = product1.getCalories() * factor1 + product2.getCalories() * factor2;
        double assertProtein = product1.getProtein() * factor1 + product2.getProtein() * factor2;
        double assertCarbs = product1.getCarbs() * factor1 + product2.getCarbs() * factor2;
        double assertFat = product1.getFat() * factor1 + product2.getFat() * factor2;
        assertEquals(assertCalories, result.calories());
        assertEquals(assertProtein, result.protein());
        assertEquals(assertCarbs, result.carbs());
        assertEquals(assertFat, result.fat());
    }

    @Test
    @DisplayName("Продукт не найден -> ProductNotFoundException")
    void calculateMacros_productNotFound_throwsException() {
        // Arrange
        String invalidProductId = "non-existent-id";
        List<DishCompositionDTO> composition = List.of(
                new DishCompositionDTO(invalidProductId, 100.0)
        );

        when(productRepository.findById(invalidProductId)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> dishService.calculateMacros(composition))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("Продукт не найден");
    }

    @Test
    @DisplayName("Нулевое количество продукта -> нулевые макросы")
    void calculateMacros_zeroAmount_returnsZeroMacros() {
        // Arrange
        String productId = "prod-001";
        Product product = new Product();
        product.setId(productId);
        product.setCalories(200.0);
        product.setProtein(10.0);
        product.setFat(5.0);
        product.setCarbs(30.0);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        List<DishCompositionDTO> composition = List.of(new DishCompositionDTO(productId, 0.0));

        // Act
        DishService.CalculatedMacros result = dishService.calculateMacros(composition);

        // Assert
        assertEquals(0.0, result.calories());
        assertEquals(0.0, result.protein());
        assertEquals(0.0, result.fat());
        assertEquals(0.0, result.carbs());
    }

    @Test
    @DisplayName("Отрицательное количество продукта -> корректный расчёт")
    void calculateMacros_negativeAmount_calculatesCorrectly() {
        // Arrange
        String productId = "prod-001";
        double amount = -1.0;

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
        double factor = amount / 100;
        double assertCalories = product.getCalories() * factor;
        double assertProtein = product.getProtein() * factor;
        double assertCarbs = product.getCarbs() * factor;
        double assertFat = product.getFat() * factor;
        assertEquals(assertCalories, result.calories());
        assertEquals(assertProtein, result.protein());
        assertEquals(assertCarbs, result.carbs());
        assertEquals(assertFat, result.fat());
    }
}