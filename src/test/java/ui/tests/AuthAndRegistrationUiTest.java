package ui.tests;

import org.testng.Assert;
import org.testng.annotations.Test;
import ui.pages.EmployeePage;
import ui.pages.LoginPage;
import ui.utils.WebDriverFactory;

/**
 * Y4 Selenium UI Test: Kiểm thử tự động Đăng nhập (thành công/thất bại) & Đăng ký tài khoản Nhân viên mới.
 */
public class AuthAndRegistrationUiTest extends BaseUiTest {

    @Test(groups = {"regression", "ui"}, description = "Kiểm thử đăng nhập sai mật khẩu hiển thị cảnh báo lỗi trên UI")
    public void testLoginWithInvalidPasswordShowsError() {
        LoginPage loginPage = new LoginPage(WebDriverFactory.getDriver());
        loginPage.open();
        loginPage.togglePasswordVisibility();
        Assert.assertEquals(loginPage.getPasswordInputType(), "text", "Nút ẩn/hiện mật khẩu phải đổi type sang text");

        loginPage.enterEmail(ADMIN_EMAIL)
                 .enterPassword("wrong_pass_999")
                 .clickLogin();

        String error = loginPage.getErrorMessage();
        Assert.assertTrue(error.contains("không chính xác") || error.contains("bị khóa"),
                "Thông báo lỗi thực tế không khớp: " + error);
    }

    @Test(groups = {"smoke", "ui"}, description = "Kiểm thử đăng nhập Admin thành công chuyển hướng Dashboard")
    public void testAdminLoginSuccess() {
        LoginPage loginPage = new LoginPage(WebDriverFactory.getDriver());
        loginPage.loginAs(ADMIN_EMAIL, ADMIN_PASS);
        loginPage.waitForDashboardRedirect();
        Assert.assertTrue(WebDriverFactory.getDriver().getCurrentUrl().contains("/admin/dashboard"));
    }

    @Test(groups = {"smoke", "ui"}, description = "Kiểm thử Đăng ký tài khoản nhân viên mới -> Đăng nhập tài khoản mới -> Dọn dữ liệu")
    public void testRegisterNewStaffAndLoginAndCleanup() {
        long suffix = System.currentTimeMillis() % 1_000_000L;
        String staffEmail = "autotest." + suffix + "@example.com";
        String staffPhone = "039" + String.format("%07d", suffix);
        String staffPass = "TestPass@2026";
        String staffName = "Auto Staff " + suffix;

        LoginPage loginPage = new LoginPage(WebDriverFactory.getDriver());
        EmployeePage employeePage = new EmployeePage(WebDriverFactory.getDriver());

        // 1. Admin đăng nhập và đăng ký tài khoản nhân viên mới
        loginPage.loginAs(ADMIN_EMAIL, ADMIN_PASS);
        loginPage.waitForDashboardRedirect();

        employeePage.open();
        employeePage.registerEmployee(staffName, staffEmail, staffPhone, staffPass, "NHANVIEN", "HoatDong");
        Assert.assertTrue(employeePage.isEmployeeDisplayed(staffEmail),
                "Tài khoản vừa đăng ký phải hiển thị trong bảng Nhân viên!");

        // 2. Đăng xuất Admin và đăng nhập bằng tài khoản mới vừa đăng ký
        loginPage.logoutAll();
        loginPage.loginAs(staffEmail, staffPass);
        loginPage.waitForStaffOrdersRedirect();
        Assert.assertTrue(WebDriverFactory.getDriver().getCurrentUrl().contains("/staff/orders"),
                "Tài khoản nhân viên vừa đăng ký phải đăng nhập được vào trang /staff/orders!");

        // 3. Đăng xuất tài khoản test và xóa dọn sạch dữ liệu test khỏi CSDL
        loginPage.logoutStaffWithCheckout();
        loginPage.loginAs(ADMIN_EMAIL, ADMIN_PASS);
        loginPage.waitForDashboardRedirect();

        employeePage.open();
        employeePage.deleteEmployeeByEmail(staffEmail);
        Assert.assertFalse(employeePage.isEmployeeDisplayed(staffEmail),
                "Tài khoản test phải được xóa sạch sau khi kiểm thử!");
    }
}
