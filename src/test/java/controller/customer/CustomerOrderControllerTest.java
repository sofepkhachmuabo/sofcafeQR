package controller.customer;

import dao.CategoryDao;
import dao.CustomerDao;
import dao.DrinkDao;
import dao.OrderDao;
import dao.TableDao;
import entity.Category;
import entity.Customer;
import entity.Drink;
import entity.Order;
import entity.Table;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import support.ServletTestSupport;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Nhóm B (TC_B01 - TC_B13): Kiểm thử MenuServlet, CheckPointsServlet và PlaceOrderServlet.
 */
class CustomerOrderControllerTest {

    @Test
    @Tag("smoke")
    @DisplayName("TC_B01 - MenuServlet nhận diện bàn từ mã QR, lưu Session/Cookie 24h và tải danh sách món đang bán")
    void tcB01_menuDetectsTableFromQrAndLoadsActiveDrinks() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/menu", "/capheQR/menu")
                .withParam("qr", "TABLE_01");

        Table table1 = new Table("Bàn 01", "TABLE_01", "Trong");
        table1.setMaBan(1);
        Drink drink = new Drink("Cà phê sữa", 29000, "", "", "DangBan", new Category(1));

        DrinkDao drinkDao = mock(DrinkDao.class);
        CategoryDao categoryDao = mock(CategoryDao.class);
        when(drinkDao.findActive()).thenReturn(List.of(drink));
        when(categoryDao.findAll()).thenReturn(List.of(new Category("Cà phê", "")));

        try (MockedConstruction<TableDao> ignored = mockConstruction(TableDao.class,
                (mock, c) -> {
                    when(mock.findAll()).thenReturn(List.of(table1));
                    when(mock.findByQR("TABLE_01")).thenReturn(table1);
                })) {
            MenuServlet servlet = new MenuServlet();
            ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
            ServletTestSupport.injectField(servlet, "categoryDao", categoryDao);

            servlet.doGet(ctx.request, ctx.response);

            assertEquals(table1, ctx.getRequestAttr("scannedTable"));
            assertEquals(1, ctx.getSessionAttr("sessionTableId"));
            assertEquals("Bàn 01", ctx.getSessionAttr("sessionTableName"));
            Cookie tableCookie = ctx.findAddedCookie("coffee_table_id");
            assertNotNull(tableCookie);
            assertEquals("1", tableCookie.getValue());
            assertEquals(86400, tableCookie.getMaxAge());
            assertEquals("/customer/menu.jsp", ctx.getForwardedPath());
        }
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B02 - MenuServlet tự động xóa Cookie thông tin khách hàng cũ để bảo mật điểm")
    void tcB02_menuClearsOldCustomerCookies() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/menu", "/capheQR/menu")
                .withCookies(
                        new Cookie("coffee_cust_name", "OldCustomer"),
                        new Cookie("coffee_cust_phone", "0900000000")
                );

        DrinkDao drinkDao = mock(DrinkDao.class);
        CategoryDao categoryDao = mock(CategoryDao.class);
        when(drinkDao.findActive()).thenReturn(Collections.emptyList());
        when(categoryDao.findAll()).thenReturn(Collections.emptyList());

        try (MockedConstruction<TableDao> ignored = mockConstruction(TableDao.class,
                (mock, c) -> when(mock.findAll()).thenReturn(Collections.emptyList()))) {
            MenuServlet servlet = new MenuServlet();
            ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
            ServletTestSupport.injectField(servlet, "categoryDao", categoryDao);

            servlet.doGet(ctx.request, ctx.response);

            Cookie clearedName = ctx.findAddedCookie("coffee_cust_name");
            Cookie clearedPhone = ctx.findAddedCookie("coffee_cust_phone");
            assertNotNull(clearedName);
            assertNotNull(clearedPhone);
            assertEquals(0, clearedName.getMaxAge());
            assertEquals(0, clearedPhone.getMaxAge());
        }
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_B03 - CheckPointsServlet tra cứu chính xác điểm tích lũy theo số điện thoại")
    void tcB03_checkPointsExactPhoneMatch() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/check-points", "/capheQR/check-points")
                .withParam("phone", "0900000010");

        Customer customer = new Customer("Nguyễn Văn A", "0900000010", "a@example.com", 120, "HoatDong");
        CustomerDao customerDao = mock(CustomerDao.class);
        when(customerDao.findByPhone("0900000010")).thenReturn(customer);

        CheckPointsServlet servlet = new CheckPointsServlet();
        ServletTestSupport.injectField(servlet, "customerDao", customerDao);
        servlet.doGet(ctx.request, ctx.response);

        String json = ctx.getResponseBody();
        assertTrue(json.contains("\"exists\": true"));
        assertTrue(json.contains("\"phone\": \"0900000010\""));
        assertTrue(json.contains("\"points\": 120"));
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B04 - CheckPointsServlet trả về exists=false khi từ khóa rỗng hoặc không tồn tại")
    void tcB04_checkPointsEmptyOrNotFound() throws Exception {
        CustomerDao customerDao = mock(CustomerDao.class);
        when(customerDao.findByPhone("0999999999")).thenReturn(null);
        when(customerDao.searchByNameOrPhone("0999999999")).thenReturn(Collections.emptyList());

        CheckPointsServlet servlet = new CheckPointsServlet();
        ServletTestSupport.injectField(servlet, "customerDao", customerDao);

        ServletTestSupport emptyCtx = new ServletTestSupport("/capheQR", "/check-points", "/capheQR/check-points")
                .withParam("query", "   ");
        servlet.doGet(emptyCtx.request, emptyCtx.response);

        ServletTestSupport missCtx = new ServletTestSupport("/capheQR", "/check-points", "/capheQR/check-points")
                .withParam("phone", "0999999999");
        servlet.doGet(missCtx.request, missCtx.response);

        assertAll(
                () -> assertTrue(emptyCtx.getResponseBody().contains("\"exists\": false")),
                () -> assertTrue(missCtx.getResponseBody().contains("\"exists\": false"))
        );
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B05 - PlaceOrderServlet báo lỗi khi thiếu tên khách hàng hoặc giỏ hàng rỗng")
    void tcB05_placeOrderMissingNameOrCart() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/place-order", "/capheQR/place-order")
                .withParam("customerName", "")
                .withParam("customerPhone", "0900000010");

        PlaceOrderServlet servlet = new PlaceOrderServlet();
        servlet.doPost(ctx.request, ctx.response);

        assertEquals("Thông tin đặt món hoặc giỏ hàng không hợp lệ!", ctx.getSessionAttr("orderError"));
        assertEquals("/capheQR/menu", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B06 - PlaceOrderServlet chặn các số điện thoại sai định dạng regex Việt Nam")
    void tcB06_placeOrderInvalidPhoneFormat() {
        PlaceOrderServlet servlet = new PlaceOrderServlet();

        assertAll(
                () -> assertPhoneRejected(servlet, "0123456789"),  // Sai đầu số 01
                () -> assertPhoneRejected(servlet, "091234567"),   // Biên dưới 9 chữ số
                () -> assertPhoneRejected(servlet, "09000000109")  // Biên trên 11 chữ số
        );
    }

    private void assertPhoneRejected(PlaceOrderServlet servlet, String badPhone) throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/place-order", "/capheQR/place-order")
                .withParam("customerName", "Khách Test")
                .withParam("customerPhone", badPhone)
                .withParams("drinkIds", "1")
                .withParams("quantities", "1");

        servlet.doPost(ctx.request, ctx.response);

        String err = (String) ctx.getSessionAttr("orderError");
        assertNotNull(err, "SĐT " + badPhone + " phải bị từ chối");
        assertTrue(err.contains("Số điện thoại không hợp lệ"));
        assertEquals("/capheQR/menu", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B07 - PlaceOrderServlet yêu cầu chọn bàn khi đặt TaiCho nhưng không có thông tin bàn")
    void tcB07_placeOrderDineInWithoutTableRejected() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/place-order", "/capheQR/place-order")
                .withParam("customerName", "Nguyễn Văn A")
                .withParam("customerPhone", "0900000010")
                .withParam("orderType", "TaiCho")
                .withParams("drinkIds", "1")
                .withParams("quantities", "1");

        CustomerDao customerDao = mock(CustomerDao.class);
        when(customerDao.findByPhone("0900000010")).thenReturn(
                new Customer("Nguyễn Văn A", "0900000010", "a@example.com", 0, "HoatDong"));

        try (MockedConstruction<TableDao> ignored = mockConstruction(TableDao.class)) {
            PlaceOrderServlet servlet = new PlaceOrderServlet();
            ServletTestSupport.injectField(servlet, "customerDao", customerDao);
            ServletTestSupport.injectField(servlet, "drinkDao", mock(DrinkDao.class));
            ServletTestSupport.injectField(servlet, "orderDao", mock(OrderDao.class));

            servlet.doPost(ctx.request, ctx.response);

            assertEquals("Vui lòng chọn số bàn quý khách đang ngồi để nhân viên phục vụ tận nơi!",
                    ctx.getSessionAttr("orderError"));
            assertEquals("/capheQR/menu", ctx.getRedirectUrl());
        }
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_B08 - PlaceOrderServlet đặt đơn MangVe cho khách mới thành công và cộng điểm tích lũy")
    void tcB08_placeOrderTakeAwayNewCustomerSuccess() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/place-order", "/capheQR/place-order")
                .withParam("customerName", "Trần Thị B")
                .withParam("customerPhone", "0300000011")
                .withParam("orderType", "MangVe")
                .withParams("drinkIds", "1")
                .withParams("quantities", "2");

        CustomerDao customerDao = mock(CustomerDao.class);
        DrinkDao drinkDao = mock(DrinkDao.class);
        OrderDao orderDao = mock(OrderDao.class);

        when(customerDao.findByPhone("0300000011")).thenReturn(null);
        Drink coffee = new Drink("Latte", 50000, "", "", "DangBan", null);
        when(drinkDao.findById(1)).thenReturn(coffee);
        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setMaHoaDon(99);
            return o;
        }).when(orderDao).create(any(Order.class));

        PlaceOrderServlet servlet = new PlaceOrderServlet();
        ServletTestSupport.injectField(servlet, "customerDao", customerDao);
        ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);

        servlet.doPost(ctx.request, ctx.response);

        ArgumentCaptor<Customer> custCap = ArgumentCaptor.forClass(Customer.class);
        verify(customerDao).create(custCap.capture());
        assertEquals("0300000011@guest.coffeepoly.com", custCap.getValue().getEmail());

        verify(customerDao).update(custCap.capture());
        assertEquals(10, custCap.getValue().getDiemTichLuy());

        ArgumentCaptor<Order> orderCap = ArgumentCaptor.forClass(Order.class);
        verify(orderDao).create(orderCap.capture());
        assertEquals("MangVe", orderCap.getValue().getLoaiHoaDon());
        assertEquals("ChoThanhToan", orderCap.getValue().getTrangThai());
        assertEquals(100000.0, orderCap.getValue().getTongTien(), 0.01);
        assertEquals("/capheQR/customer/order-success.jsp?orderId=99", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B09 - PlaceOrderServlet biên dưới 49 điểm không được áp dụng giảm giá")
    void tcB09_pointsBelow50NotDiscounted() throws Exception {
        Order saved = runOrderWithPoints(100, "49", 100000);
        assertEquals(100000.0, saved.getTongTien(), 0.01);
        assertEquals(110, saved.getCustomer().getDiemTichLuy()); // 100 + 10 điểm mới
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_B10 - PlaceOrderServlet mốc tối thiểu 50 điểm giảm 7% và tính lại điểm mới")
    void tcB10_pointsExact50Applies7PercentDiscount() throws Exception {
        Order saved = runOrderWithPoints(50, "50", 100000);
        assertEquals(93000.0, saved.getTongTien(), 0.01);
        assertEquals(9, saved.getCustomer().getDiemTichLuy()); // 50 - 50 + (93000/10000)
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B11 - PlaceOrderServlet nhập 120 điểm tự động làm tròn mốc 100 điểm giảm 14%")
    void tcB11_points120RoundsDownTo100() throws Exception {
        Order saved = runOrderWithPoints(180, "120", 100000);
        assertEquals(86000.0, saved.getTongTien(), 0.01);
        assertEquals(88, saved.getCustomer().getDiemTichLuy()); // 180 - 100 + 8
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B12 - PlaceOrderServlet nhập 250 điểm bị giới hạn tối đa 200 điểm/lần giảm 28%")
    void tcB12_pointsCappedAtMax200() throws Exception {
        Order saved = runOrderWithPoints(300, "250", 100000);
        assertEquals(72000.0, saved.getTongTien(), 0.01);
        assertEquals(107, saved.getCustomer().getDiemTichLuy()); // 300 - 200 + 7
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_B13 - PlaceOrderServlet báo lỗi khi toàn bộ số lượng món <= 0 hoặc không có món đang bán")
    void tcB13_placeOrderNonPositiveQuantitiesRejected() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/place-order", "/capheQR/place-order")
                .withParam("customerName", "Khách Test")
                .withParam("customerPhone", "0900000010")
                .withParam("orderType", "MangVe")
                .withParams("drinkIds", "1", "2")
                .withParams("quantities", "0", "-1");

        CustomerDao customerDao = mock(CustomerDao.class);
        when(customerDao.findByPhone("0900000010")).thenReturn(
                new Customer("Khách Test", "0900000010", "k@example.com", 0, "HoatDong"));
        OrderDao orderDao = mock(OrderDao.class);

        PlaceOrderServlet servlet = new PlaceOrderServlet();
        ServletTestSupport.injectField(servlet, "customerDao", customerDao);
        ServletTestSupport.injectField(servlet, "drinkDao", mock(DrinkDao.class));
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);

        servlet.doPost(ctx.request, ctx.response);

        assertEquals("Giỏ hàng của bạn không có món nào đang bán!", ctx.getSessionAttr("orderError"));
        assertEquals("/capheQR/menu", ctx.getRedirectUrl());
        verify(orderDao, never()).create(any());
    }

    private Order runOrderWithPoints(int availablePoints, String usePointsStr, double drinkPrice) throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/place-order", "/capheQR/place-order")
                .withParam("customerName", "Khách Thân Thiết")
                .withParam("customerPhone", "0900000010")
                .withParam("orderType", "MangVe")
                .withParam("usePoints", usePointsStr)
                .withParams("drinkIds", "1")
                .withParams("quantities", "1");

        Customer customer = new Customer("Khách Thân Thiết", "0900000010", "c@example.com", availablePoints, "HoatDong");
        CustomerDao customerDao = mock(CustomerDao.class);
        DrinkDao drinkDao = mock(DrinkDao.class);
        OrderDao orderDao = mock(OrderDao.class);

        when(customerDao.findByPhone("0900000010")).thenReturn(customer);
        when(drinkDao.findById(1)).thenReturn(new Drink("Món Đặc Biệt", drinkPrice, "", "", "DangBan", null));

        PlaceOrderServlet servlet = new PlaceOrderServlet();
        ServletTestSupport.injectField(servlet, "customerDao", customerDao);
        ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
        ServletTestSupport.injectField(servlet, "orderDao", orderDao);

        servlet.doPost(ctx.request, ctx.response);

        ArgumentCaptor<Order> orderCap = ArgumentCaptor.forClass(Order.class);
        verify(orderDao).create(orderCap.capture());
        return orderCap.getValue();
    }
}
