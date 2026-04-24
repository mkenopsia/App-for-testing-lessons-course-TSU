package com.example.demo.pages;

import com.example.demo.utils.AlertUtils;
import com.example.demo.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.Optional;

public class DishesPage extends BasePage {

    private static final By ADD_BUTTON = By.id("add-btn");
    private static final By SEARCH_INPUT = By.id("search-input");
    private static final By FILTER_CATEGORY = By.id("filter-category");
    private static final By ITEMS_GRID = By.id("items-grid");
    private static final By CARD_TITLE = By.className("card-title");
    private static final By CARD = By.className("card");
    private static final By DELETE_BTN = By.xpath(".//button[contains(@class, 'btn-danger') and text()='Удалить']");
    private static final By EDIT_BTN = By.xpath(".//button[contains(@class, 'btn-primary') and text()='Ред.']");

    public DishesPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Найти карточку блюда по названию
     */
    public Optional<WebElement> findDishCard(String dishName) {
        List<WebElement> cards = driver.findElements(CARD);
        return cards.stream()
                .filter(card -> {
                    try {
                        String title = card.findElement(CARD_TITLE).getText();
                        return title.contains(dishName);
                    } catch (Exception e) {
                        return false;
                    }
                })
                .findFirst();
    }

    /**
     * Проверить, что блюдо отображается в списке
     */
    public boolean hasDishCard(String dishName) {
        return findDishCard(dishName).isPresent();
    }

    /**
     * Нажать "Удалить" на карточке блюда
     */
    public DishesPage clickDeleteOnDish(String dishName) {
        WebElement card = findDishCard(dishName)
                .orElseThrow(() -> new AssertionError("Блюдо '" + dishName + "' не найдено для удаления"));

        card.findElement(DELETE_BTN).click();

        // 🔥 Принимаем подтверждение удаления
        AlertUtils.acceptConfirm(driver, 5);

        // Ждём обновления сетки
        WaitUtils.waitForDebouncedUpdate();
        WaitUtils.waitForGridLoaded(driver);

        return this;
    }

    /**
     * Нажать "Редактировать" на карточке блюда
     */
    public DishModalPage clickEditOnDish(String dishName) {
        WebElement card = findDishCard(dishName)
                .orElseThrow(() -> new AssertionError("Блюдо '" + dishName + "' не найдено для редактирования"));

        card.findElement(EDIT_BTN).click();
        return new DishModalPage(driver);
    }

    /**
     * Подождать исчезновения карточки блюда
     */
    public void waitForDishToDisappear(String dishName) {
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                .until(d -> !hasDishCard(dishName));
    }

    /**
     * Получить список названий всех блюд на странице
     */
    public List<String> getDishNames() {
        return driver.findElements(CARD_TITLE).stream()
                .map(WebElement::getText)
                .toList();
    }

    /**
     * Получить количество карточек блюд
     */
    public int getDishesCount() {
        return driver.findElements(CARD).size();
    }

    public DishModalPage clickAddDish() {
        click(ADD_BUTTON);
        return new DishModalPage(driver);
    }

    public DishesPage searchByName(String name) {
        fillField(SEARCH_INPUT, name);
        try { Thread.sleep(400); } catch (InterruptedException ignored) {}
        return this;
    }

    public DishesPage filterByCategory(String category) {
        selectOption(FILTER_CATEGORY, category);
        return this;
    }
}