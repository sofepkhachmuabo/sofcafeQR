package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import ui.utils.WebDriverFactory;

/**
 * Page Object cho màn hình CRUD Thức uống (/admin/drinks -> admin/drinks.jsp).
 */
public class DrinkPage extends BasePage {

    private final By nameInput = By.id("tenSanPham");
    private final By categorySelect = By.id("maDanhMuc");
    private final By priceInput = By.id("giaCoBan");
    private final By imageInput = By.id("hinhAnh");
    private final By statusSelect = By.id("trangThai");
    private final By descInput = By.id("moTa");
    private final By submitBtn = By.cssSelector("form[action*='/admin/drinks'][method='post'] button[type='submit']");
    private final By searchKeywordInput = By.id("drinkKeyword");
    private final By searchSubmitBtn = By.cssSelector("form[action*='/admin/drinks'][method='get'] button[type='submit']");
    private final By drinksTable = By.cssSelector("table.custom-table");

    public DrinkPage(WebDriver driver) {
        super(driver);
    }

    public DrinkPage open() {
        driver.get(WebDriverFactory.getBaseUrl() + "/admin/drinks");
        waitVisible(nameInput);
        return this;
    }

    public void createDrink(String name, String price, String status, String desc) {
        fillDrinkForm(name, price, "ca-phe-sua.jpg", status, desc, true);
        clickElement(submitBtn);
        waitVisible(drinksTable);
        filterByKeywordIfSearchExists(name);
        waitVisible(drinkRowLocator(name));
    }

    public void clickEditDrink(String drinkName) {
        filterByKeywordIfSearchExists(drinkName);
        By editLink = By.xpath(
                "//table[contains(@class,'custom-table')]//tbody//tr[contains(., '" + drinkName + "')]//a[contains(@href,'action=edit')]");
        clickElement(editLink);
        wait.until(ExpectedConditions.urlContains("action=edit"));
        waitVisible(nameInput);
    }

    public void updateDrink(String newName, String newPrice, String newStatus, String newDesc) {
        fillDrinkForm(newName, newPrice, "tra-dao.jpg", newStatus, newDesc, false);
        clickElement(submitBtn);
        waitVisible(drinksTable);
        filterByKeywordIfSearchExists(newName);
        waitVisible(drinkRowLocator(newName));
    }

    public void deleteDrink(String drinkName) {
        filterByKeywordIfSearchExists(drinkName);
        By rowLocator = drinkRowLocator(drinkName);
        By deleteLink = By.xpath(
                "//table[contains(@class,'custom-table')]//tbody//tr[contains(., '" + drinkName + "')]//a[contains(@href,'action=delete')]");
        clickElement(deleteLink);
        acceptAlertIfPresent();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(rowLocator));
    }

    public boolean isDrinkDisplayed(String drinkName) {
        filterByKeywordIfSearchExists(drinkName);
        return !driver.findElements(drinkRowLocator(drinkName)).isEmpty();
    }

    public String getDrinkRowText(String drinkName) {
        filterByKeywordIfSearchExists(drinkName);
        return waitVisible(drinkRowLocator(drinkName)).getText();
    }

    private void filterByKeywordIfSearchExists(String keyword) {
        if (!driver.findElements(searchKeywordInput).isEmpty()) {
            typeText(searchKeywordInput, keyword);
            clickElement(searchSubmitBtn);
            waitVisible(drinksTable);
        }
    }

    private By drinkRowLocator(String drinkName) {
        return By.xpath("//table[contains(@class,'custom-table')]//tbody//tr[contains(., '" + drinkName + "')]");
    }

    private void fillDrinkForm(String name, String price, String image, String status, String desc, boolean selectFirstCategory) {
        typeText(nameInput, name);
        if (selectFirstCategory) {
            Select cat = new Select(waitVisible(categorySelect));
            if (cat.getOptions().size() > 1) {
                cat.selectByIndex(1);
            }
        }
        typeText(priceInput, price);
        typeText(imageInput, image);
        selectByValue(statusSelect, status);
        typeText(descInput, desc);
    }
}
