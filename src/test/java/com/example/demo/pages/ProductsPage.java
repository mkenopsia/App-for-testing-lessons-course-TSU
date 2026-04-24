package com.example.demo.pages;

import com.example.demo.utils.AlertUtils;
import com.example.demo.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;
import java.util.Optional;

/**
 * Страница управления продуктами
 */
public class ProductsPage extends BasePage {

    // 🔥 Локаторы
    private static final By ADD_BUTTON = By.id("add-btn");
    private static final By SEARCH_INPUT = By.id("search-input");
    private static final By FILTER_CATEGORY = By.id("filter-category");
    private static final By CARD_TITLE = By.className("card-title");
    private static final By CARD = By.className("card");
    private static final By DELETE_BTN = By.xpath(".//button[contains(@class, 'btn-danger') and text()='Удалить']");
    private static final By EDIT_BTN = By.xpath(".//button[contains(@class, 'btn-primary') and text()='Ред.']");


    public ProductsPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Нажать кнопку "Добавить продукт"
     */
    public ProductModalPage clickAddProduct() {
        click(ADD_BUTTON);
        return new ProductModalPage(driver);
    }

    /**
     * Поиск по названию продукта
     */
    public ProductsPage searchByName(String name) {
        fillField(SEARCH_INPUT, name);
        try { Thread.sleep(400); } catch (InterruptedException ignored) {}
        return this;
    }

    /**
     * Фильтрация по категории
     */
    public ProductsPage filterByCategory(String category) {
        selectOption(FILTER_CATEGORY, category);
        return this;
    }

    /**
     * Получить список названий продуктов на странице
     */
    public List<String> getProductNames() {
        return driver.findElements(CARD_TITLE).stream()
                .map(WebElement::getText)
                .toList();
    }

    public Optional<WebElement> findProductCard(String productName) {
        List<WebElement> cards = driver.findElements(CARD);
        return cards.stream()
                .filter(card -> {
                    try {
                        String title = card.findElement(CARD_TITLE).getText();
                        return title.equals(productName);
                    } catch (Exception e) {
                        return false;
                    }
                })
                .findFirst();
    }

    public boolean hasProductCard(String productName) {
        return findProductCard(productName).isPresent();
    }

    public ProductsPage clickDeleteOnProduct(String productName) {
        WebElement card = findProductCard(productName)
                .orElseThrow(() -> new AssertionError("Продукт '" + productName + "' не найден для удаления"));

        card.findElement(DELETE_BTN).click();

        AlertUtils.acceptConfirm(driver, 5);

        WaitUtils.waitForDebouncedUpdate();
        WaitUtils.waitForGridLoaded(driver);

        return this;
    }

    public void waitForProductToDisappear(String productName) {
        new WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                .until(d -> !hasProductCard(productName));
    }

    public ProductModalPage clickEditOnProduct(String productName) {
        WebElement card = findProductCard(productName)
                .orElseThrow(() -> new AssertionError("Продукт '" + productName + "' не найден для редактирования"));

        card.findElement(EDIT_BTN).click();
        return new ProductModalPage(driver);
    }
}