package com.example.demo.pages;

import com.example.demo.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Модалка создания/редактирования продукта
 */
public class ProductModalPage extends BasePage {

    // 🔥 Локаторы
    private static final By NAME_INPUT = By.id("inp-name");
    private static final By CATEGORY_SELECT = By.id("inp-category");
    private static final By COOKING_SELECT = By.id("inp-cooking");
    private static final By CALORIES_INPUT = By.id("inp-cal");
    private static final By PROTEIN_INPUT = By.id("inp-pro");
    private static final By FAT_INPUT = By.id("inp-fat");
    private static final By CARBS_INPUT = By.id("inp-carb");
    private static final By FLAG_VEGAN = By.id("inp-flag-vegan");
    private static final By FLAG_GLUTEN = By.id("inp-flag-gluten");
    private static final By FLAG_SUGAR = By.id("inp-flag-sugar");
    private static final By SUBMIT_BUTTON = By.id("submit-btn");
    private static final By MODAL_OVERLAY = By.id("modal-overlay");

    public ProductModalPage(WebDriver driver) {
        super(driver);
    }

    public ProductModalPage fillBasicInfo(String name, String category, String cooking) {
        fillField(NAME_INPUT, name);
        selectOption(CATEGORY_SELECT, category);
        selectOption(COOKING_SELECT, cooking);
        return this;
    }

    public ProductModalPage fillMacros(double calories, double protein, double fat, double carbs) {
        fillField(CALORIES_INPUT, String.valueOf(calories));
        fillField(PROTEIN_INPUT, String.valueOf(protein));
        fillField(FAT_INPUT, String.valueOf(fat));
        fillField(CARBS_INPUT, String.valueOf(carbs));
        return this;
    }

    public ProductModalPage setFlags(boolean vegan, boolean glutenFree, boolean sugarFree) {
        setCheckbox(FLAG_VEGAN, vegan);
        setCheckbox(FLAG_GLUTEN, glutenFree);
        setCheckbox(FLAG_SUGAR, sugarFree);
        return this;
    }

    public ProductsPage save() {
        click(SUBMIT_BUTTON);

        WaitUtils.waitForElementInvisible(driver, MODAL_OVERLAY, 10);

        WaitUtils.waitForGridLoaded(driver);
        WaitUtils.waitForDebouncedUpdate();

        return new ProductsPage(driver);
    }

    /**
     * Сохранить и дождаться ошибки валидации
     */
    public ProductModalPage saveExpectingError() {
        click(SUBMIT_BUTTON);

        try { Thread.sleep(300); } catch (InterruptedException ignored) {}

        return this;
    }
}