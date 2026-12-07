package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import ui.utils.WebDriverFactory;

/**
 * Page Object cho màn hình Đăng nhập (/admin/login -> admin/login.jsp).
 */
public class LoginPage extends BasePage {

    private final By emailInput = By.id("email");
    private final By passwordInput = By.id("password");
    private final By togglePasswordBtn = By.id("togglePassword");
    private final By submitButton = By.cssSelector("button[type='submit']");
    private final By errorAlert = By.cssSelector(".alert-danger");
    private final By successAlert = By.cssSelector(".alert-success");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        driver.get(WebDriverFactory.getBaseUrl() + "/admin/login");
        waitVisible(emailInput);
        return this;
    }

    public LoginPage enterEmail(String email) {
        typeText(emailInput, email);
        return this;
    }

    public LoginPage enterPassword(String password) {
        typeText(passwordInput, password);
        return this;
    }

    public LoginPage togglePasswordVisibility() {
        clickElement(togglePasswordBtn);
        return this;
    }

    public String getPasswordInputType() {
        return waitVisible(passwordInput).getDomProperty("type");
    }

    public void clickLogin() {
        clickElement(submitButton);
    }

    public void loginAs(String email, String password) {
        open();
        enterEmail(email);
        enterPassword(password);
        clickLogin();
    }

    public String getErrorMessage() {
        return waitVisible(errorAlert).getText().trim();
    }

    public boolean isSuccessMessageVisible() {
        return !driver.findElements(successAlert).isEmpty();
    }

    public void waitForDashboardRedirect() {
        wait.until(ExpectedConditions.urlContains("/admin/dashboard"));
    }

    public void waitForStaffOrdersRedirect() {
        wait.until(ExpectedConditions.urlContains("/staff/orders"));
    }

    public void logoutAll() {
        driver.get(WebDriverFactory.getBaseUrl() + "/admin/logout");
        waitVisible(emailInput);
    }

    public void logoutStaffWithCheckout() {
        driver.get(WebDriverFactory.getBaseUrl() + "/admin/logout?checkout=true");
        waitVisible(emailInput);
    }
}
