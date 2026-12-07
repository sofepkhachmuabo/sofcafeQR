package filter;

import dao.UserDao;
import entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import support.ServletTestSupport;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Nhóm A (TC_A01 - TC_A03): Kiểm thử Filter phân quyền AdminAuthFilter và StaffAuthFilter.
 */
class AuthFilterTest {

    @Test
    @Tag("smoke")
    @DisplayName("TC_A01 - AdminAuthFilter chặn truy cập /admin/dashboard khi chưa đăng nhập")
    void tcA01_adminFilterBlocksUnauthenticatedRequest() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/dashboard", "/capheQR/admin/dashboard")
                .withNoSession();

        AdminAuthFilter filter = new AdminAuthFilter();
        filter.doFilter(ctx.request, ctx.response, ctx.filterChain);

        assertEquals("/capheQR/admin/login", ctx.getRedirectUrl());
        verify(ctx.filterChain, never()).doFilter(any(), any());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_A02 - AdminAuthFilter chặn tài khoản NHANVIEN không có hasAdminAccess")
    void tcA02_adminFilterBlocksStaffWithoutAdminPrivilege() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/employees", "/capheQR/admin/employees")
                .withSessionAttr("staffUser", "nv@qrcoffee.com")
                .withSessionAttr("userRole", "NHANVIEN");

        AdminAuthFilter filter = new AdminAuthFilter();
        filter.doFilter(ctx.request, ctx.response, ctx.filterChain);

        assertEquals("/capheQR/admin/login", ctx.getRedirectUrl());
        verify(ctx.filterChain, never()).doFilter(any(), any());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_A03 - StaffAuthFilter cho phép nhân viên đã đăng nhập đi qua và đồng bộ staffName")
    void tcA03_staffFilterAllowsLoggedInStaffAndSyncsName() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/staff/orders", "/capheQR/staff/orders")
                .withSessionAttr("staffUser", "nv@qrcoffee.com");

        User mockUser = new User();
        mockUser.setHoTen("Nhân Viên A");
        mockUser.setHinhAnh("avatar.png");

        try (MockedConstruction<UserDao> userDaoMock = mockConstruction(UserDao.class,
                (mock, context) -> when(mock.findByEmail("nv@qrcoffee.com")).thenReturn(mockUser))) {
            StaffAuthFilter filter = new StaffAuthFilter();
            filter.doFilter(ctx.request, ctx.response, ctx.filterChain);

            assertNull(ctx.getRedirectUrl());
            verify(ctx.filterChain, times(1)).doFilter(ctx.request, ctx.response);
            assertEquals("Nhân Viên A", ctx.getSessionAttr("staffName"));
            assertEquals("avatar.png", ctx.getSessionAttr("staffAvatar"));
            assertEquals(1, userDaoMock.constructed().size());
        }
    }
}
