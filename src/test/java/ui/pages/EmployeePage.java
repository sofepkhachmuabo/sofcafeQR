package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import ui.utils.WebDriverFactory;

/**
 * Page Object cho màn hình Quản lý / Đăng ký tài khoản Nhân viên (/admin/employees -> admin/employees.jsp).
 */
public class EmployeePage extends BasePage {

    private final By hoTenInput = By.id("hoTen");
    private final By emailInput = By.id("email");
    private final By phoneInput = By.id("soDienThoai");
    private final By passwordInput = By.id("matKhau");
    private final By roleSelect = By.id("maVaiTro");
    private final By statusSelect = By.id("trangThai");
    private final By submitBtn = By.cssSelector("form[action*='/admin/employees'][method='post'] button[type='submit']");
    private final By searchEmailInput = By.id("searchEmail");
    private final By searchSubmitBtn = By.cssSelector("form[action*='/admin/employees'][method='get'] button[type='submit']");
    private final By employeeTable = By.cssSelector("table.custom-table");

    public EmployeePage(WebDriver driver) {
        super(driver);
    }

    public EmployeePage open() {
        driver.get(WebDriverFactory.getBaseUrl() + "/admin/employees");
        waitVisible(hoTenInput);
        return this;
    }

    public void registerEmployee(String fullName, String email, String phone, String password, String roleCode, String status) {
        typeText(hoTenInput, fullName);
        typeText(emailInput, email);
        typeText(phoneInput, phone);
        typeText(passwordInput, password);
        selectByValue(roleSelect, roleCode);
        selectByValue(statusSelect, status);
        clickElement(submitBtn);
        waitVisible(employeeTable);
    }

    public void filterByEmailIfSearchExists(String email) {
        if (!driver.findElements(searchEmailInput).isEmpty()) {
            typeText(searchEmailInput, email);
            clickElement(searchSubmitBtn);
            waitVisible(employeeTable);
        }
    }

    public boolean isEmployeeDisplayed(String email) {
        filterByEmailIfSearchExists(email);
        return !driver.findElements(By.xpath(
                "//table[contains(@class,'custom-table')]//tbody//tr[contains(., '" + email + "')]")).isEmpty();
    }

    public void deleteEmployeeByEmail(String email) {
        filterByEmailIfSearchExists(email);
        By rowLocator = By.xpath(
                "//table[contains(@class,'custom-table')]//tbody//tr[contains(., '" + email + "')]");
        By deleteBtn = By.xpath(
                "//table[contains(@class,'custom-table')]//tbody//tr[contains(., '" + email + "')]//a[contains(@href,'action=delete')]");
        clickElement(deleteBtn);
        acceptAlertIfPresent();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(rowLocator));
    }
}
