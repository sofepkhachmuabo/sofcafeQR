package ui.tests;

import org.testng.Assert;
import org.testng.annotations.Test;
import ui.pages.DrinkPage;
import ui.pages.LoginPage;
import ui.utils.WebDriverFactory;

/**
 * Y4 Selenium UI Test: Kiểm thử đầy đủ CRUD (Thêm - Xem - Sửa - Xóa) trên giao diện Quản lý Đồ uống (/admin/drinks).
 */
public class DrinkCrudUiTest extends BaseUiTest {

    @Test(groups = {"smoke", "ui"}, description = "Kiểm thử đầy đủ vòng đời CRUD (Create -> Read -> Update -> Delete) trang Quản lý Đồ uống")
    public void testDrinkFullCrudLifecycle() {
        long suffix = System.currentTimeMillis() % 100_000L;
        String initialName = "Trà Ô Long Auto " + suffix;
        String updatedName = "Trà Ô Long Updated " + suffix;

        LoginPage loginPage = new LoginPage(WebDriverFactory.getDriver());
        DrinkPage drinkPage = new DrinkPage(WebDriverFactory.getDriver());

        // 1. Đăng nhập Admin
        loginPage.loginAs(ADMIN_EMAIL, ADMIN_PASS);
        loginPage.waitForDashboardRedirect();

        // 2. CREATE + READ: Thêm món uống mới và kiểm tra hiển thị trên bảng
        drinkPage.open();
        drinkPage.createDrink(initialName, "35000", "DangBan", "Mô tả kiểm thử tự động");
        Assert.assertTrue(drinkPage.isDrinkDisplayed(initialName),
                "Món mới tạo phải xuất hiện trong bảng danh sách!");

        // 3. UPDATE: Nhấn sửa món, đổi tên, giá và trạng thái NgungBan
        drinkPage.clickEditDrink(initialName);
        drinkPage.updateDrink(updatedName, "45000", "NgungBan", "Đã cập nhật qua Selenium");
        Assert.assertTrue(drinkPage.isDrinkDisplayed(updatedName),
                "Món sau khi cập nhật tên mới phải hiển thị trong bảng!");
        String rowText = drinkPage.getDrinkRowText(updatedName);
        Assert.assertTrue(rowText.contains("45") && rowText.contains("Ngừng bán"),
                "Thông tin giá (45.000đ) và trạng thái (Ngừng bán) phải được cập nhật! Actual: " + rowText);

        // 4. DELETE: Nhấn xóa món, xác nhận hộp thoại confirm và kiểm tra biến mất khỏi bảng
        drinkPage.deleteDrink(updatedName);
        Assert.assertFalse(drinkPage.isDrinkDisplayed(updatedName),
                "Món sau khi xóa không được còn xuất hiện trong bảng!");
    }
}
