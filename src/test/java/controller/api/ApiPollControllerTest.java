package controller.api;

import dao.AttendanceDao;
import entity.Order;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import support.ServletTestSupport;
import utils.JpaUtils;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Nhóm D (TC_D13 - TC_D14): Kiểm thử API Polling (OrderPollServlet và AttendancePollServlet).
 */
class ApiPollControllerTest {

    @Test
    @Tag("regression")
    @DisplayName("TC_D13 - OrderPollServlet phát hiện đơn mới và xử lý tham số lastOrderId sai định dạng")
    @SuppressWarnings("unchecked")
    void tcD13_orderPollDetectsNewOrdersAndInvalidLastOrderId() throws Exception {
        EntityManager em = mock(EntityManager.class);
        TypedQuery<Integer> intQuery = mock(TypedQuery.class);
        TypedQuery<Long> longQuery = mock(TypedQuery.class);
        TypedQuery<Order> orderQuery = mock(TypedQuery.class);

        when(em.createQuery(anyString(), eq(Integer.class))).thenReturn(intQuery);
        when(em.createQuery(anyString(), eq(Long.class))).thenReturn(longQuery);
        when(em.createQuery(anyString(), eq(Order.class))).thenReturn(orderQuery);
        when(intQuery.getSingleResult()).thenReturn(50);
        when(longQuery.getSingleResult()).thenReturn(2L);

        Order newOrder = new Order(new Date(), 85000, "ChoThanhToan", "TaiCho", null, null);
        newOrder.setMaHoaDon(50);
        when(orderQuery.setParameter(eq("lastId"), eq(48))).thenReturn(orderQuery);
        when(orderQuery.getResultList()).thenReturn(List.of(newOrder));

        try (MockedStatic<JpaUtils> jpaMock = mockStatic(JpaUtils.class)) {
            jpaMock.when(JpaUtils::getEntityManager).thenReturn(em);
            OrderPollServlet servlet = new OrderPollServlet();

            ServletTestSupport hasNewCtx = new ServletTestSupport("/capheQR", "/api/orders/poll", "/capheQR/api/orders/poll")
                    .withParam("lastOrderId", "48");
            servlet.doGet(hasNewCtx.request, hasNewCtx.response);
            String json1 = hasNewCtx.getResponseBody();
            assertAll(
                    () -> assertTrue(json1.contains("\"hasNew\":true")),
                    () -> assertTrue(json1.contains("\"maxOrderId\":50")),
                    () -> assertTrue(json1.contains("\"newOrders\":["))
            );

            ServletTestSupport invalidCtx = new ServletTestSupport("/capheQR", "/api/orders/poll", "/capheQR/api/orders/poll")
                    .withParam("lastOrderId", "abc");
            servlet.doGet(invalidCtx.request, invalidCtx.response);
            assertTrue(invalidCtx.getResponseBody().contains("\"hasNew\":false"));
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_D14 - AttendancePollServlet trả về JSON hash và gọi autoCheckoutExpiredShifts")
    void tcD14_attendancePollReturnsHash() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/api/attendance/poll", "/capheQR/api/attendance/poll");

        AttendanceDao attDao = mock(AttendanceDao.class);
        when(attDao.getTodayAttendanceHash(any(Date.class))).thenReturn("hash_123");

        AttendancePollServlet servlet = new AttendancePollServlet();
        ServletTestSupport.injectField(servlet, "attendanceDao", attDao);
        servlet.doGet(ctx.request, ctx.response);

        verify(attDao).autoCheckoutExpiredShifts(any(Date.class));
        assertEquals("{\"hash\":\"hash_123\"}", ctx.getResponseBody());
    }
}
