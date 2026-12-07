package controller.staff;

import dao.AttendanceDao;
import dao.CustomerDao;
import dao.OrderDao;
import dao.UserDao;
import entity.Attendance;
import entity.Customer;
import entity.Order;
import entity.Role;
import entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import support.ServletTestSupport;

import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Nhóm D (TC_D01 - TC_D07): Kiểm thử StaffOrderServlet, StaffOrderDetailServlet và StaffAttendanceServlet.
 */
class StaffOperationsControllerTest {

    @Test
    @Tag("regression")
    @DisplayName("TC_D01 - StaffOrderServlet xử lý heartbeat ping và phân trang load-more JSON")
    void tcD01_staffOrderPingAndLoadMoreJson() throws Exception {
        StaffOrderServlet servlet = new StaffOrderServlet();
        OrderDao orderDao = mock(OrderDao.class);
        UserDao userDao = mock(UserDao.class);
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);
        ServletTestSupport.injectField(servlet, "userDao", userDao);

        ServletTestSupport pingCtx = new ServletTestSupport("/capheQR", "/staff/orders", "/capheQR/staff/orders")
                .withParam("action", "ping");
        servlet.doGet(pingCtx.request, pingCtx.response);
        assertEquals("pong", pingCtx.getResponseBody());

        Order sample = new Order(new Date(), 45000, "ChoThanhToan", "MangVe", null, null);
        sample.setMaHoaDon(16);
        sample.setOrderDetails(Collections.emptyList());
        when(orderDao.findActiveOrders(15, 15)).thenReturn(List.of(sample));
        when(orderDao.countActiveOrders()).thenReturn(20L);

        ServletTestSupport moreCtx = new ServletTestSupport("/capheQR", "/staff/orders", "/capheQR/staff/orders")
                .withParam("action", "load-more")
                .withParam("offset", "15")
                .withParam("limit", "15")
                .withParam("status", "Active");
        servlet.doGet(moreCtx.request, moreCtx.response);

        String json = moreCtx.getResponseBody();
        assertAll(
                () -> assertTrue(json.contains("\"offset\":15")),
                () -> assertTrue(json.contains("\"limit\":15")),
                () -> assertTrue(json.contains("\"totalCount\":20")),
                () -> assertTrue(json.contains("\"loadedCount\":16")),
                () -> assertTrue(json.contains("\"hasMore\":true"))
        );
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_D02 - StaffOrderServlet hủy đơn hàng khấu trừ điểm tích lũy, cắt ghi chú <= 250 ký tự và trả JSON AJAX")
    void tcD02_staffOrderCancelDeductsPointsTruncatesNoteAndReturnsAjaxJson() throws Exception {
        String longReason = "A".repeat(260);
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/staff/orders", "/capheQR/staff/orders")
                .withParam("action", "update-status")
                .withParam("id", "10")
                .withParam("status", "DaHuy")
                .withParam("cancelReason", longReason)
                .withParam("isAjax", "true")
                .withSessionAttr("staffUser", "nv@qrcoffee.com");

        Customer customer = new Customer("Khách A", "0900000010", "a@example.com", 20, "HoatDong");
        Order order = new Order(new Date(), 120000, "ChoThanhToan", "MangVe", null, null);
        order.setMaHoaDon(10);
        order.setCustomer(customer);

        User staff = new User("NV1", "nv@qrcoffee.com", "0900000002", "123", "HoatDong", new Role("NHANVIEN", "NV"));
        OrderDao orderDao = mock(OrderDao.class);
        UserDao userDao = mock(UserDao.class);
        when(orderDao.findById(10)).thenReturn(order);
        when(userDao.findByEmail("nv@qrcoffee.com")).thenReturn(staff);

        try (MockedConstruction<CustomerDao> custMock = mockConstruction(CustomerDao.class)) {
            StaffOrderServlet servlet = new StaffOrderServlet();
            ServletTestSupport.injectField(servlet, "orderDao", orderDao);
            ServletTestSupport.injectField(servlet, "userDao", userDao);

            servlet.doPost(ctx.request, ctx.response);

            assertEquals("DaHuy", order.getTrangThai());
            assertEquals(8, customer.getDiemTichLuy());
            assertNotNull(order.getGhiChu());
            assertTrue(order.getGhiChu().length() <= 250);
            assertTrue(order.getGhiChu().endsWith("..."));
            verify(custMock.constructed().get(0)).update(customer);
            verify(orderDao).update(order);
            assertTrue(ctx.getResponseBody().contains("\"success\":true"));
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_D03 - StaffOrderDetailServlet xử lý an toàn khi thiếu ID hoặc ID đơn hàng không tồn tại")
    void tcD03_staffOrderDetailInvalidOrMissingIdRedirectsSafely() throws Exception {
        OrderDao orderDao = mock(OrderDao.class);
        when(orderDao.findById(999999)).thenReturn(null);

        StaffOrderDetailServlet servlet = new StaffOrderDetailServlet();
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);
        ServletTestSupport.injectField(servlet, "userDao", mock(UserDao.class));
        ServletTestSupport.injectField(servlet, "customerDao", mock(CustomerDao.class));

        ServletTestSupport missingCtx = new ServletTestSupport("/capheQR", "/staff/orders/detail", "/capheQR/staff/orders/detail");
        servlet.doGet(missingCtx.request, missingCtx.response);
        assertEquals("/capheQR/staff/orders", missingCtx.getRedirectUrl());

        ServletTestSupport notFoundCtx = new ServletTestSupport("/capheQR", "/staff/orders/detail", "/capheQR/staff/orders/detail")
                .withParam("id", "999999");
        servlet.doGet(notFoundCtx.request, notFoundCtx.response);
        assertEquals("Không tìm thấy đơn hàng #999999", notFoundCtx.getSessionAttr("orderError"));
        assertEquals("/capheQR/staff/orders", notFoundCtx.getRedirectUrl());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_D04 - StaffOrderDetailServlet xác nhận DaThanhToan và gán nhân viên xử lý")
    void tcD04_staffOrderDetailConfirmPaid() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/staff/orders/detail", "/capheQR/staff/orders/detail")
                .withParam("id", "15")
                .withParam("status", "DaThanhToan")
                .withParam("note", "Đã thu tiền")
                .withSessionAttr("staffUser", "nv@qrcoffee.com");

        Order order = new Order(new Date(), 70000, "DaGiao", "TaiCho", null, null);
        order.setMaHoaDon(15);
        User staff = new User("NV1", "nv@qrcoffee.com", "0900000002", "123", "HoatDong", new Role("NHANVIEN", "NV"));

        OrderDao orderDao = mock(OrderDao.class);
        UserDao userDao = mock(UserDao.class);
        when(orderDao.findById(15)).thenReturn(order);
        when(userDao.findByEmail("nv@qrcoffee.com")).thenReturn(staff);

        StaffOrderDetailServlet servlet = new StaffOrderDetailServlet();
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);
        ServletTestSupport.injectField(servlet, "userDao", userDao);
        ServletTestSupport.injectField(servlet, "customerDao", mock(CustomerDao.class));

        servlet.doPost(ctx.request, ctx.response);

        assertEquals("DaThanhToan", order.getTrangThai());
        assertEquals(staff, order.getUser());
        assertEquals("Đã thu tiền", order.getGhiChu());
        verify(orderDao).update(order);
        assertEquals("/capheQR/staff/orders?status=DaThanhToan", ctx.getRedirectUrl());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_D05 - StaffAttendanceServlet kiểm tra biên 15 phút khi check-in (CoMat vs DiMuon)")
    void tcD05_staffAttendanceCheckIn15MinBoundary() throws Exception {
        Attendance onTime = executeCheckInWithDeadlineOffset(10_000L);
        Attendance late = executeCheckInWithDeadlineOffset(-60_000L);

        assertAll(
                () -> assertEquals("CoMat", onTime.getTrangThai()),
                () -> assertEquals("Vào ca đúng giờ", onTime.getGhiChu()),
                () -> assertEquals("DiMuon", late.getTrangThai()),
                () -> assertTrue(late.getGhiChu().contains("Đi muộn"))
        );
    }

    private Attendance executeCheckInWithDeadlineOffset(long offsetFromNowMs) throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/staff/attendance", "/capheQR/staff/attendance")
                .withParam("action", "checkin")
                .withParam("tenCa", "Ca Sáng (07:00 - 13:00)")
                .withSessionAttr("staffUser", "nv@qrcoffee.com");

        User staff = new User("NV1", "nv@qrcoffee.com", "0900000002", "123", "HoatDong", new Role("NHANVIEN", "NV"));
        staff.setMaNguoiDung(2);

        AttendanceDao attDao = mock(AttendanceDao.class);
        UserDao userDao = mock(UserDao.class);
        when(userDao.findByEmail("nv@qrcoffee.com")).thenReturn(staff);
        when(attDao.findActiveShiftByUser(eq(2), any(Date.class))).thenReturn(null);
        when(attDao.findByUserAndDate(eq(2), any(Date.class))).thenReturn(null);

        Date deadline = new Date(System.currentTimeMillis() + offsetFromNowMs);
        Calendar spiedCal = spy(Calendar.getInstance());
        doReturn(deadline).when(spiedCal).getTime();
        doReturn(deadline.getTime()).when(spiedCal).getTimeInMillis();

        try (MockedStatic<Calendar> calMock = mockStatic(Calendar.class, CALLS_REAL_METHODS)) {
            calMock.when(Calendar::getInstance).thenReturn(spiedCal);

            StaffAttendanceServlet servlet = new StaffAttendanceServlet();
            ServletTestSupport.injectField(servlet, "attendanceDao", attDao);
            ServletTestSupport.injectField(servlet, "userDao", userDao);
            servlet.doPost(ctx.request, ctx.response);
        }

        ArgumentCaptor<Attendance> cap = ArgumentCaptor.forClass(Attendance.class);
        verify(attDao).create(cap.capture());
        return cap.getValue();
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_D06 - StaffAttendanceServlet check-out sớm trước >10 phút ghi nhận VeSom và hủy Session")
    void tcD06_staffAttendanceEarlyCheckoutMarksVeSomAndLogsOut() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/staff/attendance", "/capheQR/staff/attendance")
                .withParam("action", "checkout")
                .withParam("maChamCong", "21")
                .withSessionAttr("staffUser", "nv@qrcoffee.com");

        User staff = new User("NV1", "nv@qrcoffee.com", "0900000002", "123", "HoatDong", new Role("NHANVIEN", "NV"));
        staff.setMaNguoiDung(2);

        Attendance active = new Attendance(staff, new Date(), "Ca Sáng (07:00 - 13:00)",
                new Date(System.currentTimeMillis() - 3600_000L * 4), null, 0.0, "CoMat", "Vào ca đúng giờ");
        active.setMaChamCong(21);

        AttendanceDao attDao = mock(AttendanceDao.class);
        UserDao userDao = mock(UserDao.class);
        when(userDao.findByEmail("nv@qrcoffee.com")).thenReturn(staff);
        when(attDao.findById(21)).thenReturn(active);

        Date endThreshold = new Date(System.currentTimeMillis() + 600_000L);
        Calendar spiedCal = spy(Calendar.getInstance());
        doReturn(endThreshold).when(spiedCal).getTime();

        try (MockedStatic<Calendar> calMock = mockStatic(Calendar.class, CALLS_REAL_METHODS)) {
            calMock.when(Calendar::getInstance).thenReturn(spiedCal);

            StaffAttendanceServlet servlet = new StaffAttendanceServlet();
            ServletTestSupport.injectField(servlet, "attendanceDao", attDao);
            ServletTestSupport.injectField(servlet, "userDao", userDao);
            servlet.doPost(ctx.request, ctx.response);
        }

        assertEquals("VeSom", active.getTrangThai());
        assertTrue(active.getSoGioLam() >= 3.9);
        verify(attDao).update(active);
        assertTrue(ctx.isSessionInvalidated());
        assertTrue(ctx.getRedirectUrl().startsWith("/capheQR/admin/login?msg="));
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_D07 - StaffAttendanceServlet Ca Linh Hoạt luôn chấm CoMat ở mọi khung giờ")
    void tcD07_staffAttendanceFlexibleShiftAlwaysCoMat() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/staff/attendance", "/capheQR/staff/attendance")
                .withParam("action", "checkin")
                .withParam("tenCa", "Ca Linh Hoạt")
                .withSessionAttr("staffUser", "nv@qrcoffee.com");

        User staff = new User("NV1", "nv@qrcoffee.com", "0900000002", "123", "HoatDong", new Role("NHANVIEN", "NV"));
        staff.setMaNguoiDung(2);

        AttendanceDao attDao = mock(AttendanceDao.class);
        UserDao userDao = mock(UserDao.class);
        when(userDao.findByEmail("nv@qrcoffee.com")).thenReturn(staff);
        when(attDao.findActiveShiftByUser(eq(2), any(Date.class))).thenReturn(null);
        when(attDao.findByUserAndDate(eq(2), any(Date.class))).thenReturn(null);

        StaffAttendanceServlet servlet = new StaffAttendanceServlet();
        ServletTestSupport.injectField(servlet, "attendanceDao", attDao);
        ServletTestSupport.injectField(servlet, "userDao", userDao);
        servlet.doPost(ctx.request, ctx.response);

        ArgumentCaptor<Attendance> cap = ArgumentCaptor.forClass(Attendance.class);
        verify(attDao).create(cap.capture());
        assertEquals("CoMat", cap.getValue().getTrangThai());
        assertEquals("Ca làm linh hoạt", cap.getValue().getGhiChu());
    }
}
