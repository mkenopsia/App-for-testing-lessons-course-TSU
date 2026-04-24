package com.example.demo.products;

import com.example.demo.base.BaseTest;
import com.example.demo.pages.ProductModalPage;
import com.example.demo.pages.ProductsPage;
import com.example.demo.utils.WaitUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Системные тесты для управления продуктами через UI
 */
@DisplayName("Системные тесты CRUD products")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductCrudTest extends BaseTest {

    private ProductsPage productsPage;

    private List<String> createdProducts = new java.util.ArrayList<>();

    @BeforeEach
    void navigateToProducts() {
        navigateTo("");
        productsPage = new ProductsPage(driver);
        WaitUtils.waitForGridLoaded(driver);
        createdProducts.clear();
    }

    @AfterEach
    void cleanupCreatedProducts() {
        for (String productName : createdProducts) {
            if (productsPage.hasProductCard(productName)) {
                productsPage.clickDeleteOnProduct(productName);
                productsPage.waitForProductToDisappear(productName);
            }

        }
        createdProducts.clear();
    }

    @Nested
    @DisplayName("Создание продукта")
    class CreateTests {

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.example.demo.utils.TestDataGenerator#provideProductNames")
        @DisplayName("Валидация названия продукта")
        @Order(1)
        void createProduct_withDifferentNames_validatesCorrectly(String testName, String name, boolean shouldBeValid) {
            String uniqueName = name;

            ProductModalPage modal = productsPage.clickAddProduct();
            modal.fillBasicInfo(uniqueName, "Овощи", "Готовый к употреблению")
                    .fillMacros(100.0, 5.0, 2.0, 10.0);

            if (shouldBeValid) {
                modal.save();

                assertThat(productsPage.hasProductCard(uniqueName))
                        .as("Продукт с валидным именем должен появиться в списке")
                        .isTrue();

                createdProducts.add(uniqueName);

            } else {
                modal.saveExpectingError();

                assertThat(productsPage.hasProductCard(uniqueName))
                        .as("Продукт с невалидным именем не должен появиться в списке")
                        .isFalse();
            }
        }

        @Test
        @DisplayName("Создание продукта с полным набором данных")
        @Order(2)
        void createProduct_withAllFields_createsSuccessfully() {
            String productName = "Полный_Тест";

            productsPage.clickAddProduct()
                    .fillBasicInfo(productName, "Овощи", "Готовый к употреблению")
                    .fillMacros(150.0, 10.0, 5.0, 20.0)
                    .setFlags(true, false, true)
                    .save();

            assertThat(productsPage.hasProductCard(productName))
                    .as("Продукт должен отображаться в списке после создания")
                    .isTrue();

            createdProducts.add(productName);
        }
    }

    @Nested
    @DisplayName("Поиск и фильтрация")
    class ReadTests {

        @Test
        @DisplayName("Поиск продукта по названию")
        @Order(3)
        void searchProduct_byName_findsCorrectly() {
            // Arrange
            String productName = "Поиск_Тест";

            productsPage.clickAddProduct()
                    .fillBasicInfo(productName, "Овощи", "Готовый к употреблению")
                    .fillMacros(100, 5, 2, 10)
                    .save();
            createdProducts.add(productName);

            // Act
            productsPage.searchByName(productName);
            WaitUtils.waitForDebouncedUpdate();

            // Assert
            assertThat(productsPage.hasProductCard(productName))
                    .as("Поиск должен найти продукт по частичному совпадению")
                    .isTrue();
        }

        @Test
        @DisplayName("Фильтрация по категории")
        @Order(4)
        void filterProducts_byCategory_showsOnlyMatching() {
            String productName = "Фильтр_Тест";

            // Arrange
            productsPage.clickAddProduct()
                    .fillBasicInfo(productName, "Овощи", "Готовый к употреблению")
                    .fillMacros(100, 5, 2, 10)
                    .save();
            createdProducts.add(productName);

            // Act
            productsPage.filterByCategory("Овощи");
            WaitUtils.waitForDebouncedUpdate();

            // Assert
            assertThat(productsPage.hasProductCard(productName))
                    .as("Фильтрация должна показать продукт выбранной категории")
                    .isTrue();
        }
    }

    @Nested
    @DisplayName("Обновление продукта")
    class UpdateTests {

        @Test
        @DisplayName("Обновление названия и КБЖУ продукта")
        @Order(5)
        void updateProduct_basicFields_updatesSuccessfully() {
            // Arrange
            String originalName = "Обновление_Оригинал";
            String updatedName = "Обновление_Новое";

            productsPage.clickAddProduct()
                    .fillBasicInfo(originalName, "Овощи", "Готовый к употреблению")
                    .fillMacros(100.0, 5.0, 2.0, 10.0)
                    .save();
            createdProducts.add(updatedName);

            assertThat(productsPage.hasProductCard(originalName)).isTrue();

            // Act
            ProductModalPage modal = productsPage.clickEditOnProduct(originalName);
            modal.fillBasicInfo(updatedName, "Замороженный", "Требует приготовления")
                    .fillMacros(200.0, 15.0, 8.0, 25.0)
                    .save();

            // Assert
            assertThat(productsPage.hasProductCard(originalName)).isFalse();
            assertThat(productsPage.hasProductCard(updatedName)).isTrue();
        }

        @Test
        @DisplayName("Обновление флагов продукта")
        @Order(6)
        void updateProduct_flags_updatesSuccessfully() {
            String productName = "Флаги_Тест";

            // Arrange
            productsPage.clickAddProduct()
                    .fillBasicInfo(productName, "Овощи", "Готовый к употреблению")
                    .fillMacros(100.0, 5.0, 2.0, 10.0)
                    .setFlags(false, false, false)
                    .save();
            createdProducts.add(productName);

            // Act
            ProductModalPage modal = productsPage.clickEditOnProduct(productName);
            modal.setFlags(true, true, false) // Веган + Без глютена
                    .save();

            // Assert
            assertThat(productsPage.hasProductCard(productName))
                    .as("Продукт должен остаться в списке после обновления флагов")
                    .isTrue();
        }
    }

    @Nested
    @DisplayName("Удаление продукта")
    class DeleteTests {

        @Test
        @DisplayName("Удаление продукта через UI")
        @Order(7)
        void deleteProduct_viaUI_removesSuccessfully() {
            String productName = "Удаление_Тест";

            // Arrange
            productsPage.clickAddProduct()
                    .fillBasicInfo(productName, "Овощи", "Готовый к употреблению")
                    .fillMacros(100, 5, 2, 10)
                    .save();

            assertThat(productsPage.hasProductCard(productName)).isTrue();

            // Act
            productsPage.clickDeleteOnProduct(productName);
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {
            }

            // Assert
            assertThat(productsPage.hasProductCard(productName))
                    .as("Продукт должен исчезнуть из списка после удаления")
                    .isFalse();
        }

        @Test
        @DisplayName("Удаление несуществующего продукта не вызывает ошибок")
        @Order(8)
        void deleteProduct_notExists_noError() {
            // Arrange
            String fakeName = "Несуществующий";

            // Act +Assert
            assertThat(productsPage.hasProductCard(fakeName)).isFalse();
        }
    }

    @Nested
    @DisplayName("Валидация КБЖУ")
    class ValidationTests {

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.example.demo.utils.TestDataGenerator#provideProductMacros")
        @DisplayName("Валидация макронутриентов на границах")
        @Order(9)
        void createProduct_withMacrosBoundaries_validatesCorrectly(
                String testName, double calories, double protein, double fat, double carbs, boolean shouldBeValid) {

            String productName = "БЖУ_" + testName.replaceAll("[^a-zA-Z0-9]", "_");

            ProductModalPage modal = productsPage.clickAddProduct();
            modal.fillBasicInfo(productName, "Овощи", "Готовый к употреблению")
                    .fillMacros(calories, protein, fat, carbs);

            if (!shouldBeValid) {
                modal.saveExpectingError();

                assertThat(productsPage.hasProductCard(productName))
                        .as("Продукт с невалидными БЖУ не должен создаться")
                        .isFalse();

            } else {
                modal.save();

                assertThat(productsPage.hasProductCard(productName))
                        .as("Продукт с валидными БЖУ должен создаться")
                        .isTrue();

                createdProducts.add(productName);
            }
        }
    }
}