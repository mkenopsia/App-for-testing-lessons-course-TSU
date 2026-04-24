package com.example.demo.utils;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;
import java.util.List;

/**
 * Утилиты для ожиданий в UI-тестах.
 */
public class WaitUtils {

    private WaitUtils() {}

    /**
     * Ждать загрузки карточек
     */
    public static void waitForGridLoaded(WebDriver driver) {
        new WebDriverWait(driver, Duration.ofSeconds(3)).until(
                d -> d.findElements(By.className("card")).size() > 0 ||
                        d.findElement(By.id("items-grid")).getText().contains("Ничего не найдено")
        );
    }

    public static void waitForDebouncedUpdate() {
        try { Thread.sleep(500); } catch (InterruptedException ignored) {}
    }

    /**
     * Ждать пока элемент станет невидимым
     */
    public static void waitForElementInvisible(WebDriver driver, By locator, int seconds) {
        new WebDriverWait(driver, Duration.ofSeconds(seconds))
                .until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }
}