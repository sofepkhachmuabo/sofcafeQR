package controller.admin;

import dao.AttendanceDao;
import dao.CustomerDao;
import dao.DrinkDao;
import dao.OrderDao;
import dao.TableDao;
import dao.UserDao;
import entity.Attendance;
import entity.Drink;
import entity.Order;
import entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import support.ServletTestSupport;
import utils.JpaUtils;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Nhóm D (TC_D08 - TC_D12): Kiểm thử InvoiceServlet, AttendanceServlet, DashboardServlet và RevenueReportServlet.
 */
class AdminOperationsReportTest {

    @Test
    @Tag("regression")
    @DisplayName("TC_D08 - InvoiceServlet fallback ngày sai định dạng về hôm nay và hỗ trợ date=all")
    void tcD08_invoiceDateFallbackAndAllFilter() throws Exception {
        OrderDao orderDao = mock(OrderDao.class);
        OrderDao.OrderStats stats = new OrderDao.OrderStats();
        stats.totalCount = 5;
        stats.totalRevenue = 250000;
        when(orderDao.getOrderStats(any(), any(), eq("All"))).thenReturn(stats);
        when(orderDao.findByDateRange(any(), any(), eq("All"))).thenReturn(Collections.emptyList());

        TableDao tableDao = mock(TableDao.class);
        DrinkDao drinkDao = mock(DrinkDao.class);
        UserDao userDao = mock(UserDao.class);
        when(tableDao.findAll()).thenReturn(Collections.emptyList());
        when(drinkDao.findAll()).thenReturn(Collections.emptyList());
        when(userDao.findAll()).thenReturn(Collections.emptyList());

        ServletTestSupport badDateCtx = new ServletTestSupport("/capheQR", "/admin/invoices", "/capheQR/admin/invoices")
                .withParam("date", "sai-dinh-dang")
                .withParam("status", "All");
        InvoiceServlet servlet = badDateCtx.initServlet(new InvoiceServlet());
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);
        ServletTestSupport.injectField(servlet, "tableDao", tableDao);
        ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
        ServletTestSupport.injectField(servlet, "userDao", userDao);

        servlet.doGet(badDateCtx.request, badDateCtx.response);
        String todayStr = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        assertEquals(todayStr, badDateCtx.getRequestAttr("selectedDate"));
        assertEquals("/admin/invoices.jsp", badDateCtx.getForwardedPath());

        ServletTestSupport allCtx = new ServletTestSupport("/capheQR", "/admin/invoices", "/capheQR/admin/invoices")
                .withParam("date", "all");
        servlet.doGet(allCtx.request, allCtx.response);
        verify(orderDao).findByDateRange(isNull(), isNull(), eq("All"));
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_D09 - InvoiceServlet tạo hóa đơn mới bỏ qua món sl=0 và tính đúng tổng tiền")
    void tcD09_invoiceInsertSkipsZeroQuantityAndComputesTotal() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/invoices", "/capheQR/admin/invoices")
                .withParam("action", "insert")
                .withParam("loaiHoaDon", "MangVe")
                .withParam("trangThai", "ChoThanhToan")
                .withParams("drinkId", "1", "2")
                .withParams("quantity", "2", "0")
                .withSessionAttr("adminUser", "admin@qrcoffee.com");

        OrderDao orderDao = mock(OrderDao.class);
        DrinkDao drinkDao = mock(DrinkDao.class);
        UserDao userDao = mock(UserDao.class);
        when(userDao.findByEmail("admin@qrcoffee.com")).thenReturn(new User());
        when(drinkDao.findById(1)).thenReturn(new Drink("Bạc xỉu", 30000, "", "", "DangBan", null));
        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setMaHoaDon(77);
            return o;
        }).when(orderDao).create(any(Order.class));

        InvoiceServlet servlet = new InvoiceServlet();
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);
        ServletTestSupport.injectField(servlet, "customerDao", mock(CustomerDao.class));
        ServletTestSupport.injectField(servlet, "tableDao", mock(TableDao.class));
        ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
        ServletTestSupport.injectField(servlet, "userDao", userDao);

        servlet.doPost(ctx.request, ctx.response);

        ArgumentCaptor<Order> cap = ArgumentCaptor.forClass(Order.class);
        verify(orderDao).create(cap.capture());
        assertEquals(60000.0, cap.getValue().getTongTien(), 0.01);
        assertEquals(1, cap.getValue().getOrderDetails().size());
        assertTrue(((String) ctx.getSessionAttr("adminSuccess")).contains("#77"));
        assertEquals("/capheQR/admin/invoices", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_D10 - AttendanceServlet quick-batch chỉ điểm danh nhân viên HoatDong chưa có bản ghi ngày đó")
    void tcD10_attendanceQuickBatchOnlyActiveMissingEmployees() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/attendance", "/capheQR/admin/attendance")
                .withParam("action", "quick-batch")
                .withParam("batchDate", "2026-11-30");

        User u1 = new User("NV1", "u1@example.com", "0901", "1", "HoatDong", null); u1.setMaNguoiDung(1);
        User u2 = new User("NV2", "u2@example.com", "0902", "1", "HoatDong", null); u2.setMaNguoiDung(2);
        User u3 = new User("NV3", "u3@example.com", "0903", "1", "HoatDong", null); u3.setMaNguoiDung(3);
        User uLocked = new User("NV4", "u4@example.com", "0904", "1", "BiKhoa", null); uLocked.setMaNguoiDung(4);

        AttendanceDao attDao = mock(AttendanceDao.class);
        UserDao userDao = mock(UserDao.class);
        when(userDao.findAll()).thenReturn(List.of(u1, u2, u3, uLocked));
        when(attDao.findByUserAndDate(eq(1), any())).thenReturn(new Attendance());
        when(attDao.findByUserAndDate(eq(2), any())).thenReturn(null);
        when(attDao.findByUserAndDate(eq(3), any())).thenReturn(null);

        AttendanceServlet servlet = new AttendanceServlet();
        ServletTestSupport.injectField(servlet, "attendanceDao", attDao);
        ServletTestSupport.injectField(servlet, "userDao", userDao);
        servlet.doPost(ctx.request, ctx.response);

        verify(attDao, times(2)).create(any(Attendance.class));
        assertEquals("/capheQR/admin/attendance?date=2026-11-30", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_D11 - DashboardServlet lọc đúng tháng hợp lệ và fallback tháng hiện tại khi param sai")
    @SuppressWarnings("unchecked")
    void tcD11_dashboardMonthFilterAndInvalidFallback() throws Exception {
        EntityManager em = mock(EntityManager.class);
        TypedQuery<Object[]> objQuery = mock(TypedQuery.class);
        TypedQuery<Long> longQuery = mock(TypedQuery.class);
        TypedQuery<Order> orderQuery = mock(TypedQuery.class);

        when(em.createQuery(anyString(), eq(Object[].class))).thenReturn(objQuery);
        when(em.createQuery(anyString(), eq(Long.class))).thenReturn(longQuery);
        when(em.createQuery(anyString(), eq(Order.class))).thenReturn(orderQuery);

        when(objQuery.setParameter(anyString(), any())).thenReturn(objQuery);
        when(objQuery.setMaxResults(anyInt())).thenReturn(objQuery);
        when(objQuery.getSingleResult()).thenReturn(new Object[]{500000.0, 12L});
        when(objQuery.getResultList()).thenReturn(Collections.emptyList());

        when(longQuery.getSingleResult()).thenReturn(25L);

        when(orderQuery.setParameter(anyString(), any())).thenReturn(orderQuery);
        when(orderQuery.setMaxResults(anyInt())).thenReturn(orderQuery);
        when(orderQuery.getResultList()).thenReturn(Collections.emptyList());

        try (MockedStatic<JpaUtils> jpaMock = mockStatic(JpaUtils.class)) {
            jpaMock.when(JpaUtils::getEntityManager).thenReturn(em);
            DashboardServlet servlet = new DashboardServlet();

            ServletTestSupport validCtx = new ServletTestSupport("/capheQR", "/admin/dashboard", "/capheQR/admin/dashboard")
                    .withParam("month", "2026-11");
            servlet.doGet(validCtx.request, validCtx.response);

            assertEquals("2026-11", validCtx.getRequestAttr("selectedMonth"));
            assertEquals("11/2026", validCtx.getRequestAttr("displayMonth"));
            assertEquals(500000.0, validCtx.getRequestAttr("totalRevenue"));
            assertEquals("/admin/dashboard.jsp", validCtx.getForwardedPath());

            ServletTestSupport badCtx = new ServletTestSupport("/capheQR", "/admin/dashboard", "/capheQR/admin/dashboard")
                    .withParam("month", "invalid");
            servlet.doGet(badCtx.request, badCtx.response);
            String currentMonth = new SimpleDateFormat("yyyy-MM").format(new Date());
            assertEquals(currentMonth, badCtx.getRequestAttr("selectedMonth"));
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_D12 - RevenueReportServlet tính doanh thu, tổng đơn và AOV từ hóa đơn DaThanhToan")
    @SuppressWarnings("unchecked")
    void tcD12_revenueReportCalculatesKpisAndAov() throws Exception {
        EntityManager em = mock(EntityManager.class);
        TypedQuery<Object[]> objQuery = mock(TypedQuery.class);

        when(em.createQuery(anyString(), eq(Object[].class))).thenReturn(objQuery);
        when(objQuery.setParameter(anyString(), any())).thenReturn(objQuery);
        when(objQuery.getSingleResult()).thenReturn(new Object[]{300000.0, 6L});
        when(objQuery.getResultList()).thenReturn(Collections.emptyList());

        try (MockedStatic<JpaUtils> jpaMock = mockStatic(JpaUtils.class)) {
            jpaMock.when(JpaUtils::getEntityManager).thenReturn(em);

            ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/revenue", "/capheQR/admin/revenue")
                    .withParam("startDate", "2026-11-01")
                    .withParam("endDate", "2026-11-30");

            RevenueReportServlet servlet = new RevenueReportServlet();
            servlet.doGet(ctx.request, ctx.response);

            assertEquals(300000.0, (Double) ctx.getRequestAttr("totalRevenue"), 0.01);
            assertEquals(6L, ctx.getRequestAttr("totalOrders"));
            assertEquals(50000.0, (Double) ctx.getRequestAttr("aov"), 0.01);
            assertEquals("2026-11-01", ctx.getRequestAttr("startDateStr"));
            assertEquals("2026-11-30", ctx.getRequestAttr("endDateStr"));
            assertEquals("/admin/revenue.jsp", ctx.getForwardedPath());
        }
    }
}
