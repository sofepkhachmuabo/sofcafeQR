package controller.admin;

import dao.AttendanceDao;
import dao.UserDao;
import entity.Attendance;
import entity.Role;
import entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import support.ServletTestSupport;

import java.util.Calendar;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Nhóm A (TC_A04 - TC_A10): Kiểm thử LoginServlet (Đăng nhập phân quyền, chặn ca, đăng xuất theo scope).
 */
class LoginServletTest {

    @Test
    @Tag("smoke")
    @DisplayName("TC_A04 - Đăng nhập Admin hợp lệ cấp đồng thời quyền Admin và Staff")
    void tcA04_adminLoginSuccess() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/login", "/capheQR/admin/login")
                .withParam("email", "admin@qrcoffee.com")
                .withParam("password", "123456");

        User admin = new User("Quản Trị Viên", "admin@qrcoffee.com", "0900000001", "123456", "HoatDong",
                new Role("ADMIN", "Quản trị viên"));

        try (MockedConstruction<UserDao> userMock = mockConstruction(UserDao.class,
                (mock, c) -> when(mock.findByEmail("admin@qrcoffee.com")).thenReturn(admin))) {
            LoginServlet servlet = new LoginServlet();
            servlet.doPost(ctx.request, ctx.response);

            assertEquals(Boolean.TRUE, ctx.getSessionAttr("hasAdminAccess"));
            assertEquals(Boolean.TRUE, ctx.getSessionAttr("hasStaffAccess"));
            assertEquals("ADMIN", ctx.getSessionAttr("userRole"));
            assertEquals("/capheQR/admin/dashboard", ctx.getRedirectUrl());
            assertEquals(1, userMock.constructed().size());
        }
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_A05 - Đăng nhập Nhân viên hợp lệ tự động điểm danh vào ca và chuyển tới /staff/orders")
    void tcA05_staffLoginAutoCheckInSuccess() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/login", "/capheQR/admin/login")
                .withParam("email", "nv@qrcoffee.com")
                .withParam("password", "123456");

        User staff = new User("Lê Nhân Viên", "nv@qrcoffee.com", "0900000002", "123456", "HoatDong",
                new Role("NHANVIEN", "Nhân viên"));
        staff.setMaNguoiDung(2);

        try (MockedConstruction<UserDao> userMock = mockConstruction(UserDao.class,
                (mock, c) -> when(mock.findByEmail("nv@qrcoffee.com")).thenReturn(staff));
             MockedConstruction<AttendanceDao> attMock = mockConstruction(AttendanceDao.class,
                (mock, c) -> {
                    when(mock.findByUserAndDate(eq(2), any(Date.class))).thenReturn(null);
                    when(mock.findActiveShiftByUser(eq(2), any(Date.class))).thenReturn(null);
                    when(mock.autoCheckInOnLogin(eq(staff), any(Date.class))).thenReturn("Tự động vào ca thành công!");
                })) {
            LoginServlet servlet = new LoginServlet();
            servlet.doPost(ctx.request, ctx.response);

            assertNull(ctx.getSessionAttr("hasAdminAccess"));
            assertEquals(Boolean.TRUE, ctx.getSessionAttr("hasStaffAccess"));
            assertEquals("NHANVIEN", ctx.getSessionAttr("staffRole"));
            assertEquals("Tự động vào ca thành công!", ctx.getSessionAttr("orderSuccess"));
            assertEquals("/capheQR/staff/orders", ctx.getRedirectUrl());
            verify(attMock.constructed().get(0)).autoCheckoutExpiredShifts(any(Date.class));
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_A06 - Đăng nhập thất bại khi sai mật khẩu hoặc tài khoản bị khóa")
    void tcA06_loginFailWrongPasswordOrLocked() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/login", "/capheQR/admin/login")
                .withParam("email", "locked@qrcoffee.com")
                .withParam("password", "123456");

        User lockedUser = new User("NV Khóa", "locked@qrcoffee.com", "0900000003", "123456", "BiKhoa",
                new Role("NHANVIEN", "Nhân viên"));

        try (MockedConstruction<UserDao> ignored = mockConstruction(UserDao.class,
                (mock, c) -> when(mock.findByEmail("locked@qrcoffee.com")).thenReturn(lockedUser))) {
            LoginServlet servlet = new LoginServlet();
            servlet.doPost(ctx.request, ctx.response);

            assertEquals("Email, mật khẩu không chính xác hoặc tài khoản đã bị khóa!", ctx.getRequestAttr("errorMessage"));
            assertEquals("locked@qrcoffee.com", ctx.getRequestAttr("oldEmail"));
            assertEquals("/admin/login.jsp", ctx.getForwardedPath());
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_A07 - Chặn nhân viên đăng nhập lại khi đã kết thúc Ca Sáng trước 13:30")
    void tcA07_blockStaffReloginAfterMorningShiftEnded() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/login", "/capheQR/admin/login")
                .withParam("email", "nv@qrcoffee.com")
                .withParam("password", "123456");

        User staff = new User("Lê Nhân Viên", "nv@qrcoffee.com", "0900000002", "123456", "HoatDong",
                new Role("NHANVIEN", "Nhân viên"));
        staff.setMaNguoiDung(2);

        Attendance completedMorning = new Attendance();
        completedMorning.setTenCa("Ca Sáng (07:00 - 13:00)");
        completedMorning.setGioRa(new Date());

        Calendar morningBoundary = Calendar.getInstance();
        morningBoundary.set(Calendar.HOUR_OF_DAY, 13);
        morningBoundary.set(Calendar.MINUTE, 29);

        try (MockedConstruction<UserDao> ignoredUser = mockConstruction(UserDao.class,
                (mock, c) -> when(mock.findByEmail("nv@qrcoffee.com")).thenReturn(staff));
             MockedConstruction<AttendanceDao> ignoredAtt = mockConstruction(AttendanceDao.class,
                (mock, c) -> {
                    when(mock.findActiveShiftByUser(eq(2), any(Date.class))).thenReturn(null);
                    when(mock.findByUserAndDate(eq(2), any(Date.class))).thenReturn(completedMorning);
                });
             var calMock = mockStatic(Calendar.class, CALLS_REAL_METHODS)) {
            calMock.when(Calendar::getInstance).thenReturn(morningBoundary);

            LoginServlet servlet = new LoginServlet();
            servlet.doPost(ctx.request, ctx.response);

            String err = (String) ctx.getRequestAttr("errorMessage");
            assertNotNull(err);
            assertTrue(err.contains("Ca Sáng"));
            assertEquals("/admin/login.jsp", ctx.getForwardedPath());
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_A08 - Chặn nhân viên đăng nhập lại khi đã kết thúc Ca Chiều trong khung 13:30 - 19:14")
    void tcA08_blockStaffReloginAfterAfternoonShiftEnded() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/login", "/capheQR/admin/login")
                .withParam("email", "nv@qrcoffee.com")
                .withParam("password", "123456");

        User staff = new User("Lê Nhân Viên", "nv@qrcoffee.com", "0900000002", "123456", "HoatDong",
                new Role("NHANVIEN", "Nhân viên"));
        staff.setMaNguoiDung(2);

        Attendance completedAfternoon = new Attendance();
        completedAfternoon.setTenCa("Ca Chiều (14:00 - 19:00)");
        completedAfternoon.setGioRa(new Date());

        Calendar afternoonBoundary = Calendar.getInstance();
        afternoonBoundary.set(Calendar.HOUR_OF_DAY, 19);
        afternoonBoundary.set(Calendar.MINUTE, 14);

        try (MockedConstruction<UserDao> ignoredUser = mockConstruction(UserDao.class,
                (mock, c) -> when(mock.findByEmail("nv@qrcoffee.com")).thenReturn(staff));
             MockedConstruction<AttendanceDao> ignoredAtt = mockConstruction(AttendanceDao.class,
                (mock, c) -> {
                    when(mock.findActiveShiftByUser(eq(2), any(Date.class))).thenReturn(null);
                    when(mock.findByUserAndDate(eq(2), any(Date.class))).thenReturn(completedAfternoon);
                });
             var calMock = mockStatic(Calendar.class, CALLS_REAL_METHODS)) {
            calMock.when(Calendar::getInstance).thenReturn(afternoonBoundary);

            LoginServlet servlet = new LoginServlet();
            servlet.doPost(ctx.request, ctx.response);

            String err = (String) ctx.getRequestAttr("errorMessage");
            assertNotNull(err);
            assertTrue(err.contains("Ca Chiều"));
            assertEquals("/admin/login.jsp", ctx.getForwardedPath());
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_A09 - Đăng xuất scope=staff chỉ xóa phiên Staff và giữ nguyên Admin đang đăng nhập")
    void tcA09_logoutStaffScopeKeepsAdminSession() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/logout", "/capheQR/admin/logout")
                .withParam("scope", "staff")
                .withSessionAttr("adminUser", "admin@qrcoffee.com")
                .withSessionAttr("hasAdminAccess", true)
                .withSessionAttr("staffUser", "nv@qrcoffee.com")
                .withSessionAttr("hasStaffAccess", true);

        LoginServlet servlet = new LoginServlet();
        servlet.doGet(ctx.request, ctx.response);

        assertFalse(ctx.isSessionInvalidated());
        assertNull(ctx.getSessionAttr("staffUser"));
        assertNull(ctx.getSessionAttr("hasStaffAccess"));
        assertEquals("admin@qrcoffee.com", ctx.getSessionAttr("adminUser"));
        assertEquals("/capheQR/admin/login?action=logout", ctx.getRedirectUrl());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_A10 - Đăng xuất kèm checkout=true tự động chốt GioRa, tính SoGioLam và hủy Session")
    void tcA10_logoutWithAutoCheckout() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/logout", "/capheQR/admin/logout")
                .withParam("checkout", "true")
                .withSessionAttr("staffUser", "nv@qrcoffee.com");

        User staff = new User("Lê Nhân Viên", "nv@qrcoffee.com", "0900000002", "123456", "HoatDong",
                new Role("NHANVIEN", "Nhân viên"));
        staff.setMaNguoiDung(2);

        Attendance activeShift = new Attendance();
        activeShift.setGioVao(new Date(System.currentTimeMillis() - 3600_000L * 2)); // 2 giờ trước
        activeShift.setGioRa(null);

        try (MockedConstruction<UserDao> ignoredUser = mockConstruction(UserDao.class,
                (mock, c) -> when(mock.findByEmail("nv@qrcoffee.com")).thenReturn(staff));
             MockedConstruction<AttendanceDao> attMock = mockConstruction(AttendanceDao.class,
                (mock, c) -> when(mock.findActiveShiftByUser(eq(2), any(Date.class))).thenReturn(activeShift))) {
            LoginServlet servlet = new LoginServlet();
            servlet.doGet(ctx.request, ctx.response);

            assertNotNull(activeShift.getGioRa());
            assertTrue(activeShift.getSoGioLam() >= 1.9);
            assertTrue(activeShift.getGhiChu().contains("Tự động kết thúc ca khi đăng xuất giao ca"));
            verify(attMock.constructed().get(0)).update(activeShift);
            assertTrue(ctx.isSessionInvalidated());
            assertEquals("/capheQR/admin/login?action=logout", ctx.getRedirectUrl());
        }
    }
}
