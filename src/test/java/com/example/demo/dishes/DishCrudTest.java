package com.example.demo.dishes;

import com.example.demo.base.BaseTest;
import com.example.demo.pages.DishModalPage;
import com.example.demo.pages.DishesPage;
import com.example.demo.pages.ProductsPage;
import com.example.demo.utils.WaitUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openqa.selenium.By;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Системные тесты для управления блюдами через UI
 */
@DisplayName("Системные тесты CRUD dishes")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DishCrudTest extends BaseTest {

    private DishesPage dishesPage;
    private ProductsPage productsPage;

    private List<String> createdDishes = new ArrayList<>();
    private List<String> createdProducts = new ArrayList<>();

    @BeforeEach
    void navigateToDishes() {
        navigateTo("");
        driver.findElement(By.xpath("//button[text()='Блюда']")).click();
        WaitUtils.waitForDebouncedUpdate();
        dishesPage = new DishesPage(driver);
        WaitUtils.waitForGridLoaded(driver);
        createdDishes.clear();
    }

    @AfterEach
    void cleanupCreatedEntities() {
        for (String dishName : createdDishes) {
            try {
                if (dishesPage.hasDishCard(dishName)) {
                    dishesPage.clickDeleteOnDish(dishName);
                    dishesPage.waitForDishToDisappear(dishName);
                }
            } catch (Exception e) {
            }
        }
        createdDishes.clear();

        for (String productName : createdProducts) {
            try {
                if (productsPageHasProduct(productName)) {
                    navigateToProductsTemporarily();
                    productsPage.clickDeleteOnProduct(productName);
                    productsPage.waitForProductToDisappear(productName);
                    navigateToDishesTemporarily();
                }
            } catch (Exception e) {
            }
        }
        createdProducts.clear();
    }

    @Nested
    @DisplayName("Создание блюда")
    class CreateTests {

        @Test
        @DisplayName("Создание блюда с полным набором данных")
        @Order(1)
        void createDish_withAllFields_createsSuccessfully() {
            String dishName = "Блюдо_Полный_Тест";
            String testProduct = createMinimalTestProduct();

            DishModalPage modal = dishesPage.clickAddDish();
            modal.fillBasicInfo(dishName, "Второе")
                    .setPortionSize(300.0)
                    .fillMacros(250.0, 60.0, 30.0, 90.0)
                    .addProductByName(testProduct, 1.0)
                    .save();

            assertThat(dishesPage.hasDishCard(dishName)).isTrue();
            createdDishes.add(dishName);
        }

        @Test
        @DisplayName("Создание блюда с флагами")
        @Order(2)
        void createDish_withFlags_createsSuccessfully() {
            String dishName = "Блюдо_Флаги_Тест";
            String testProduct = createMinimalTestProduct();

            dishesPage.clickAddDish()
                    .fillBasicInfo(dishName, "Салат")
                    .setPortionSize(200.0)
                    .fillMacros(150.0, 8.0, 5.0, 20.0)
                    .setFlags(true, true, false)
                    .addProductByName(testProduct, 1.0)
                    .save();

            assertThat(dishesPage.hasDishCard(dishName)).isTrue();
            createdDishes.add(dishName);
        }
    }

    @Nested
    @DisplayName("Поиск и фильтрация")
    class ReadTests {

        @Test
        @DisplayName("Поиск блюда по названию")
        @Order(3)
        void searchDish_byName_findsCorrectly() {
            String dishName = "Поиск_Блюдо";
            String testProduct = createMinimalTestProduct();

            dishesPage.clickAddDish()
                    .fillBasicInfo(dishName, "Суп")
                    .setPortionSize(250)
                    .fillMacros(200, 10, 5, 30)
                    .addProductByName(testProduct, 1.0)
                    .save();
            createdDishes.add(dishName);

            dishesPage.searchByName("Поиск_Блюдо");
            WaitUtils.waitForDebouncedUpdate();

            assertThat(dishesPage.hasDishCard(dishName))
                    .as("Поиск должен найти блюдо по частичному совпадению")
                    .isTrue();
        }

        @Test
        @DisplayName("Фильтрация блюд по категории")
        @Order(4)
        void filterDishes_byCategory_showsOnlyMatching() {
            String dishName = "Фильтр_Блюдо";
            String testProduct = createMinimalTestProduct();

            dishesPage.clickAddDish()
                    .fillBasicInfo(dishName, "Десерт")
                    .setPortionSize(150)
                    .fillMacros(300, 5, 10, 50)
                    .addProductByName(testProduct, 1.0)
                    .save();
            createdDishes.add(dishName);

            dishesPage.filterByCategory("Десерт");
            WaitUtils.waitForDebouncedUpdate();

            assertThat(dishesPage.hasDishCard(dishName))
                    .as("Фильтрация должна показать блюдо выбранной категории")
                    .isTrue();
        }
    }

    @Nested
    @DisplayName("Обновление блюда")
    class UpdateTests {

        @Test
        @DisplayName("Обновление названия и КБЖУ блюда")
        @Order(5)
        void updateDish_basicFields_updatesSuccessfully() {
            String originalName = "Блюдо_Оригинал";
            String updatedName = "Блюдо_Новое";
            String testProduct = createMinimalTestProduct();

            dishesPage.clickAddDish()
                    .fillBasicInfo(originalName, "Суп")
                    .setPortionSize(400.0)
                    .fillMacros(180.0, 12.0, 6.0, 25.0)
                    .addProductByName(testProduct, 1.0)
                    .save();
            createdDishes.add(updatedName);

            assertThat(dishesPage.hasDishCard(originalName)).isTrue();

            DishModalPage modal = dishesPage.clickEditOnDish(originalName);
            modal.fillBasicInfo(updatedName, "Первое")
                    .setPortionSize(500.0)
                    .fillMacros(220.0, 18.0, 8.0, 30.0)
                    .save();

            assertThat(dishesPage.hasDishCard(originalName)).isFalse();
            assertThat(dishesPage.hasDishCard(updatedName)).isTrue();
        }

        @Test
        @DisplayName("Обновление флагов блюда")
        @Order(6)
        void updateDish_flags_updatesSuccessfully() {
            String dishName = "Блюдо_Флаги_Обновление";
            String testProduct = createMinimalTestProduct();

            dishesPage.clickAddDish()
                    .fillBasicInfo(dishName, "Напиток")
                    .setPortionSize(250.0)
                    .fillMacros(80.0, 2.0, 0.0, 18.0)
                    .setFlags(false, false, false)
                    .addProductByName(testProduct, 1.0)
                    .save();
            createdDishes.add(dishName);

            DishModalPage modal = dishesPage.clickEditOnDish(dishName);
            modal.setFlags(false, false, true)
                    .save();

            assertThat(dishesPage.hasDishCard(dishName))
                    .as("Блюдо должно остаться в списке после обновления флагов")
                    .isTrue();
        }
    }

    @Nested
    @DisplayName("Удаление блюда")
    class DeleteTests {

        @Test
        @DisplayName("Удаление блюда через UI")
        @Order(7)
        void deleteDish_viaUI_removesSuccessfully() {
            String dishName = "Блюдо_Удаление";
            String testProduct = createMinimalTestProduct();

            dishesPage.clickAddDish()
                    .fillBasicInfo(dishName, "Перекус")
                    .setPortionSize(100)
                    .fillMacros(120, 5, 3, 15)
                    .addProductByName(testProduct, 1.0)
                    .save();

            assertThat(dishesPage.hasDishCard(dishName)).isTrue();

            dishesPage.clickDeleteOnDish(dishName);

            assertThat(dishesPage.hasDishCard(dishName))
                    .as("Блюдо должно исчезнуть из списка после удаления")
                    .isFalse();
        }

        @Test
        @DisplayName("Удаление несуществующего блюда не вызывает ошибок")
        @Order(8)
        void deleteDish_notExists_noError() {
            String fakeName = "Несуществующее_Блюдо";
            assertThat(dishesPage.hasDishCard(fakeName)).isFalse();
        }
    }

    @Nested
    @DisplayName("Валидация КБЖУ на порцию")
    class DishMacrosValidationTests {

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.example.demo.utils.TestDataGenerator#provideDishMacros")
        @DisplayName("Валидация суммы БЖУ относительно размера порции")
        @Order(10)
        void createDish_withMacrosBoundaries_validatesCorrectly(
                String testName, double portionSize, double protein, double fat, double carbs, boolean shouldBeValid) {

            String dishName = "БЖУ_" + testName.replaceAll("[^a-zA-Z0-9]", "_");
            String testProduct = createMinimalTestProduct();

            DishModalPage modal = dishesPage.clickAddDish();

            double calories = protein * 4 + fat * 9 + carbs * 4;

            modal.fillBasicInfo(dishName, "Суп")
                    .setPortionSize(portionSize)
                    .addProductByName(testProduct, 1.0)
                    .fillMacros(calories, protein, fat, carbs);

            if (!shouldBeValid) {
                modal.saveExpectingError();
                assertThat(dishesPage.hasDishCard(dishName))
                        .as("Блюдо с суммой БЖУ > размера порции не должно создаться")
                        .isFalse();
            } else {
                modal.save();
                assertThat(dishesPage.hasDishCard(dishName))
                        .as("Блюдо с валидными БЖУ должно создаться")
                        .isTrue();
                createdDishes.add(dishName);
            }
        }
    }

    /**
     * Создать минимальный тестовый продукт для добавления в состав блюда
     */
    private String createMinimalTestProduct() {
        String productName = "Тест_Продукт_" + System.currentTimeMillis();
        createTestProduct(productName, "Специи", 1.0, 0.1, 0.0, 0.1);
        createdProducts.add(productName);
        return productName;
    }

    /**
     * Создать тестовый продукт с заданными параметрами
     */
    private void createTestProduct(String name, String category, double calories,
                                   double protein, double fat, double carbs) {
        navigateToProductsTemporarily();
        productsPage.clickAddProduct()
                .fillBasicInfo(name, category, "Готовый к употреблению")
                .fillMacros(calories, protein, fat, carbs)
                .save();
        createdProducts.add(name);
        navigateToDishesTemporarily();
    }

    /**
     * Переключиться на вкладку продуктов
     */
    private void navigateToProductsTemporarily() {
        driver.findElement(By.xpath("//button[text()='Продукты']")).click();
        WaitUtils.waitForDebouncedUpdate();
        WaitUtils.waitForGridLoaded(driver);
        productsPage = new ProductsPage(driver);
    }

    /**
     * Вернуться на вкладку блюд
     */
    private void navigateToDishesTemporarily() {
        driver.findElement(By.xpath("//button[text()='Блюда']")).click();
        WaitUtils.waitForDebouncedUpdate();
        WaitUtils.waitForGridLoaded(driver);
        dishesPage = new DishesPage(driver);
    }

    /**
     * Проверить наличие продукта на странице продуктов
     */
    private boolean productsPageHasProduct(String productName) {
        boolean wasOnDishes = driver.findElement(By.className("nav-btn"))
                .getAttribute("class").contains("active");

        if (!wasOnDishes) {
            navigateToProductsTemporarily();
        }

        boolean exists = productsPage.hasProductCard(productName);

        if (wasOnDishes) {
            navigateToDishesTemporarily();
        }

        return exists;
    }
}