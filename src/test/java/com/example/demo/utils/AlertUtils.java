package com.example.demo.utils;

import org.openqa.selenium.Alert;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;

/**
 * Утилита для работы с нативными браузерными диалогами
 */
public class AlertUtils {

    private AlertUtils() {}

    /**
     * ОК на confirm
     */
    public static void acceptConfirm(WebDriver driver, int timeoutSeconds) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
        Alert alert = wait.until(org.openqa.selenium.support.ui.ExpectedConditions.alertIsPresent());
        alert.accept(); // 🔥 Нажимает "ОК"
    }

    /**
     * Отмена
     */
    public static void dismissConfirm(WebDriver driver, int timeoutSeconds) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
        Alert alert = wait.until(org.openqa.selenium.support.ui.ExpectedConditions.alertIsPresent());
        alert.dismiss(); // 🔥 Нажимает "Отмена"
    }

    /**
     * Получить текст из alert/confirm
     */
    public static String getAlertText(WebDriver driver, int timeoutSeconds) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
        Alert alert = wait.until(org.openqa.selenium.support.ui.ExpectedConditions.alertIsPresent());
        return alert.getText();
    }
}