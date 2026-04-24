package com.example.demo.pages;

import com.example.demo.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class DishModalPage extends BasePage {

    private static final By NAME_INPUT = By.id("inp-name");
    private static final By CATEGORY_SELECT = By.id("inp-category");
    private static final By PORTION_SIZE_INPUT = By.id("inp-portion-size");
    private static final By CALORIES_INPUT = By.id("inp-cal");
    private static final By PROTEIN_INPUT = By.id("inp-pro");
    private static final By FAT_INPUT = By.id("inp-fat");
    private static final By CARBS_INPUT = By.id("inp-carb");
    private static final By FLAG_VEGAN = By.id("inp-flag-vegan");
    private static final By FLAG_GLUTEN = By.id("inp-flag-gluten");
    private static final By FLAG_SUGAR = By.id("inp-flag-sugar");
    private static final By ADD_COMPOSITION_BTN = By.xpath("//button[text()='+ Добавить продукт']");
    private static final By COMPOSITION_CONTAINER = By.id("composition-container");
    private static final By AUTO_CALC_DISPLAY = By.id("auto-calc-display");
    private static final By SUBMIT_BUTTON = By.id("submit-btn");
    private static final By MACROS_ERROR_DISH = By.id("macros-error-dish");
    private static final By MODAL_OVERLAY = By.id("modal-overlay");

    public DishModalPage(WebDriver driver) {
        super(driver);
    }

    public DishModalPage fillBasicInfo(String name, String category) {
        fillField(NAME_INPUT, name);

        waitForSelectOptions(CATEGORY_SELECT, 2);
        selectOption(CATEGORY_SELECT, category);
        return this;
    }

    public DishModalPage setPortionSize(double size) {
        fillField(PORTION_SIZE_INPUT, String.valueOf(size));
        return this;
    }

    public DishModalPage fillMacros(double calories, double protein, double fat, double carbs) {
        fillField(CALORIES_INPUT, String.valueOf(calories));
        fillField(PROTEIN_INPUT, String.valueOf(protein));
        fillField(FAT_INPUT, String.valueOf(fat));
        fillField(CARBS_INPUT, String.valueOf(carbs));
        return this;
    }

    public DishModalPage setFlags(boolean vegan, boolean glutenFree, boolean sugarFree) {
        setCheckbox(FLAG_VEGAN, vegan);
        setCheckbox(FLAG_GLUTEN, glutenFree);
        setCheckbox(FLAG_SUGAR, sugarFree);
        return this;
    }

    public DishModalPage addProductToComposition(String productNameSubstring, double amount) {
        click(ADD_COMPOSITION_BTN);

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(1));
        wait.until(driver ->
                driver.findElements(By.cssSelector("#composition-container .product-select")).size() > 0
        );

        List<WebElement> selects = driver.findElements(By.cssSelector("#composition-container .product-select"));
        WebElement lastSelect = selects.get(selects.size() - 1);

        wait.until(d -> {
            Select select = new Select(lastSelect);
            return select.getOptions().size() > 1;
        });

        Select select = new Select(lastSelect);
        boolean found = false;
        for (WebElement option : select.getOptions()) {
            if (option.getText().contains(productNameSubstring)) {
                option.click();
                found = true;
                break;
            }
        }

        if (!found) {
            throw new AssertionError(
                    "Продукт с именем '" + productNameSubstring + "' не найден в списке. " +
                            "Доступные: " + select.getOptions().stream().map(WebElement::getText).toList()
            );
        }

        List<WebElement> inputs = driver.findElements(By.cssSelector("#composition-container .amount-input"));
        WebElement lastInput = inputs.get(inputs.size() - 1);
        lastInput.clear();
        lastInput.sendKeys(String.valueOf(amount));

        try { Thread.sleep(200); } catch (InterruptedException ignored) {}

        return this;
    }

    public String getAutoCalcDisplay() {
        return getText(AUTO_CALC_DISPLAY);
    }

    /**
     * Сохранить блюдо
     */
    public DishesPage save() {

        click(SUBMIT_BUTTON);

        try { Thread.sleep(500); } catch (InterruptedException ignored) {}

        if (hasPortionMacrosError()) {
            return new DishesPage(driver);
        }

        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}

        WaitUtils.waitForGridLoaded(driver);

        return new DishesPage(driver);
    }

    /**
     * Сохранить с ожиданием ошибки валидации
     */
    public DishModalPage saveExpectingError() {
        click(SUBMIT_BUTTON);
        WaitUtils.waitForDebouncedUpdate();
        return this;
    }

    public boolean hasPortionMacrosError() {
        return isElementVisible(MACROS_ERROR_DISH);
    }

    protected void waitForSelectOptions(By selectLocator, int minOptions) {
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                .until(d -> {
                    Select select = new Select(d.findElement(selectLocator));
                    return select.getOptions().size() >= minOptions;
                });
    }

    /**
     * Добавить продукт в состав по частичному совпадению имени
     */
    public DishModalPage addProductByName(String productNameSubstring, double amount) {
        click(ADD_COMPOSITION_BTN);

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(3));
        wait.until(d -> d.findElements(By.cssSelector("#composition-container .product-select")).size() > 0);

        List<WebElement> selects = driver.findElements(By.cssSelector("#composition-container .product-select"));
        Select select = new Select(selects.get(selects.size() - 1));

        boolean found = false;
        for (WebElement option : select.getOptions()) {
            if (option.getText().contains(productNameSubstring)) {
                option.click();
                found = true;
                break;
            }
        }

        if (!found) {
            throw new AssertionError("Продукт '" + productNameSubstring + "' не найден. Доступны: " +
                    select.getOptions().stream().map(WebElement::getText).toList());
        }

        List<WebElement> inputs = driver.findElements(By.cssSelector("#composition-container .amount-input"));
        WebElement lastInput = inputs.get(inputs.size() - 1);
        lastInput.clear();
        lastInput.sendKeys(String.valueOf(amount));

        WaitUtils.waitForDebouncedUpdate();

        return this;
    }
}