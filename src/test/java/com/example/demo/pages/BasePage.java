package com.example.demo.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Базовый класс для всех страниц (Page Object Model)
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    public BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(2));
    }

    /**
     * Найти элемент и дождаться его видимости
     */
    protected WebElement waitForElement(By locator) {
        return wait.until(d -> d.findElement(locator));
    }

    /**
     * Клик по элементу с ожиданием
     */
    protected void click(By locator) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));

        WebElement element = wait.until(ExpectedConditions.presenceOfElementLocated(locator));

        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);

        wait.until(ExpectedConditions.elementToBeClickable(element));

        try {
            //обычный клик
            element.click();
        } catch (ElementClickInterceptedException e) {
            //  клик через JavaScript
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
        }
    }

    /**
     * Ввод текста в поле
     */
    protected void fillField(By locator, String text) {
        WebElement field = waitForElement(locator);
        field.clear();
        field.sendKeys(text);
    }

    /**
     * Получить текст элемента
     */
    protected String getText(By locator) {
        return waitForElement(locator).getText();
    }

    /**
     * Проверка видимости элемента
     */
    protected boolean isElementVisible(By locator) {
        try {
            return waitForElement(locator).isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Выбрать опцию в select по видимому тексту с ожиданием
     */
    protected void selectOption(By selectLocator, String optionText) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(3));

        WebElement selectElement = wait.until(
                ExpectedConditions.presenceOfElementLocated(selectLocator)
        );

        wait.until(d -> {
            Select select = new Select(d.findElement(selectLocator));
            return select.getOptions().size() > 1;
        });

        Select select = new Select(selectElement);
        try {
            select.selectByVisibleText(optionText);
        } catch (NoSuchElementException e) {
            List<String> available = select.getOptions().stream()
                    .map(WebElement::getText)
                    .filter(t -> !t.trim().isEmpty())
                    .toList();
            throw new AssertionError();
        }
    }

    /**
     * Установить чекбокс
     */
    protected void setCheckbox(By checkboxLocator, boolean checked) {
        WebElement checkbox = driver.findElement(checkboxLocator);
        if (checkbox.isSelected() != checked) {
            checkbox.click();
        }
    }
}