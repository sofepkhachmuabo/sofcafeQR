package controller.admin;

import dao.CategoryDao;
import dao.CustomerDao;
import dao.DrinkDao;
import dao.RoleDao;
import dao.TableDao;
import dao.UserDao;
import entity.Category;
import entity.Customer;
import entity.Drink;
import entity.Role;
import entity.Table;
import entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import support.ServletTestSupport;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Nhóm C (TC_C01 - TC_C11): Kiểm thử CRUD Quản trị (DrinkServlet, TableServlet, CustomerServlet, EmployeeServlet).
 */
class AdminCrudControllerTest {

    @Test
    @Tag("smoke")
    @DisplayName("TC_C01 - DrinkServlet thêm món uống mới hợp lệ và chuyển hướng danh sách")
    void tcC01_insertDrinkSuccess() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/drinks", "/capheQR/admin/drinks")
                .withParam("action", "insert")
                .withParam("tenSanPham", "Cà phê muối")
                .withParam("giaCoBan", "35000")
                .withParam("hinhAnh", "muoi.jpg")
                .withParam("moTa", "Đậm đà")
                .withParam("trangThai", "DangBan")
                .withParam("maDanhMuc", "1");

        DrinkDao drinkDao = mock(DrinkDao.class);
        CategoryDao categoryDao = mock(CategoryDao.class);
        Category cat = new Category("Cà phê", "");
        cat.setMaDanhMuc(1);
        when(categoryDao.findById(1)).thenReturn(cat);

        DrinkServlet servlet = new DrinkServlet();
        ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
        ServletTestSupport.injectField(servlet, "categoryDao", categoryDao);

        servlet.doPost(ctx.request, ctx.response);

        ArgumentCaptor<Drink> cap = ArgumentCaptor.forClass(Drink.class);
        verify(drinkDao).create(cap.capture());
        assertEquals("Cà phê muối", cap.getValue().getTenSanPham());
        assertEquals(35000.0, cap.getValue().getGiaCoBan(), 0.01);
        assertEquals(cat, cap.getValue().getCategory());
        assertEquals("/capheQR/admin/drinks", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C02 - DrinkServlet cập nhật giá bán và trạng thái món uống")
    void tcC02_updateDrinkSuccess() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/drinks", "/capheQR/admin/drinks")
                .withParam("action", "update")
                .withParam("id", "1")
                .withParam("tenSanPham", "Trà đào")
                .withParam("giaCoBan", "42000")
                .withParam("hinhAnh", "dao.jpg")
                .withParam("moTa", "Ít đường")
                .withParam("trangThai", "NgungBan")
                .withParam("maDanhMuc", "2");

        Drink existing = new Drink("Trà đào cũ", 30000, "", "", "DangBan", null);
        existing.setMaSanPham(1);
        DrinkDao drinkDao = mock(DrinkDao.class);
        CategoryDao categoryDao = mock(CategoryDao.class);
        when(drinkDao.findById(1)).thenReturn(existing);
        when(categoryDao.findById(2)).thenReturn(new Category(2));

        DrinkServlet servlet = new DrinkServlet();
        ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
        ServletTestSupport.injectField(servlet, "categoryDao", categoryDao);

        servlet.doPost(ctx.request, ctx.response);

        verify(drinkDao).update(existing);
        assertEquals(42000.0, existing.getGiaCoBan(), 0.01);
        assertEquals("NgungBan", existing.getTrangThai());
        assertEquals("/capheQR/admin/drinks", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C03 - DrinkServlet xử lý action=edit nạp form sửa và action=delete xóa món")
    void tcC03_drinkEditAndDelete() throws Exception {
        Drink existing = new Drink("Trà sữa", 38000, "", "", "DangBan", null);
        DrinkDao drinkDao = mock(DrinkDao.class);
        CategoryDao categoryDao = mock(CategoryDao.class);
        when(drinkDao.findById(1)).thenReturn(existing);
        when(drinkDao.findAll()).thenReturn(Collections.singletonList(existing));
        when(categoryDao.findAll()).thenReturn(Collections.emptyList());

        DrinkServlet servlet = new DrinkServlet();
        ServletTestSupport.injectField(servlet, "drinkDao", drinkDao);
        ServletTestSupport.injectField(servlet, "categoryDao", categoryDao);

        ServletTestSupport editCtx = new ServletTestSupport("/capheQR", "/admin/drinks", "/capheQR/admin/drinks")
                .withParam("action", "edit")
                .withParam("id", "1");
        servlet.doGet(editCtx.request, editCtx.response);

        assertEquals(Boolean.TRUE, editCtx.getRequestAttr("isEdit"));
        assertEquals(existing, editCtx.getRequestAttr("selectedDrink"));
        assertEquals("/admin/drinks.jsp", editCtx.getForwardedPath());

        ServletTestSupport delCtx = new ServletTestSupport("/capheQR", "/admin/drinks", "/capheQR/admin/drinks")
                .withParam("action", "delete")
                .withParam("id", "10");
        servlet.doGet(delCtx.request, delCtx.response);

        verify(drinkDao).delete(10);
        assertEquals("/capheQR/admin/drinks", delCtx.getRedirectUrl());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_C04 - TableServlet thêm bàn bỏ trống maCodeQR tự động sinh mã TABLE_XX")
    void tcC04_insertTableAutoGeneratesQrCode() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/tables", "/capheQR/admin/tables")
                .withParam("action", "insert")
                .withParam("tenBan", "Bàn VIP 01")
                .withParam("maCodeQR", "")
                .withParam("trangThai", "Trong");

        TableDao tableDao = mock(TableDao.class);
        when(tableDao.findByTenBan("Bàn VIP 01")).thenReturn(null);
        doAnswer(inv -> {
            Table t = inv.getArgument(0);
            t.setMaBan(5);
            return t;
        }).when(tableDao).create(any(Table.class));

        TableServlet servlet = new TableServlet();
        ServletTestSupport.injectField(servlet, "tableDao", tableDao);
        servlet.doPost(ctx.request, ctx.response);

        ArgumentCaptor<Table> cap = ArgumentCaptor.forClass(Table.class);
        verify(tableDao).update(cap.capture());
        assertEquals("TABLE_05", cap.getValue().getMaCodeQR());
        assertNotNull(ctx.getSessionAttr("tableSuccess"));
        assertEquals("/capheQR/admin/tables", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C05 - TableServlet chặn thêm mới khi trùng tên bàn hoặc trùng mã QR")
    void tcC05_insertTableDuplicateNameOrQrBlocked() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/tables", "/capheQR/admin/tables")
                .withParam("action", "insert")
                .withParam("tenBan", "Bàn 01")
                .withParam("maCodeQR", "TABLE_01");

        TableDao tableDao = mock(TableDao.class);
        when(tableDao.findByTenBan("Bàn 01")).thenReturn(new Table("Bàn 01", "TABLE_01", "Trong"));
        when(tableDao.findAll()).thenReturn(Collections.emptyList());

        TableServlet servlet = new TableServlet();
        ServletTestSupport.injectField(servlet, "tableDao", tableDao);
        servlet.doPost(ctx.request, ctx.response);

        String err = (String) ctx.getRequestAttr("errorMessage");
        assertNotNull(err);
        assertTrue(err.contains("đã tồn tại"));
        verify(tableDao, never()).create(any());
        assertEquals("/admin/tables.jsp", ctx.getForwardedPath());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C06 - TableServlet chặn cập nhật khi tên bàn rỗng hoặc trùng bàn khác")
    void tcC06_updateTableEmptyOrDuplicateBlocked() throws Exception {
        Table b1 = new Table("Bàn 01", "TABLE_01", "Trong");
        b1.setMaBan(1);
        Table b2 = new Table("Bàn 02", "TABLE_02", "Trong");
        b2.setMaBan(2);

        TableDao tableDao = mock(TableDao.class);
        when(tableDao.findById(1)).thenReturn(b1);
        when(tableDao.findByTenBan("Bàn 02")).thenReturn(b2);
        when(tableDao.findAll()).thenReturn(Collections.emptyList());

        TableServlet servlet = new TableServlet();
        ServletTestSupport.injectField(servlet, "tableDao", tableDao);

        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/tables", "/capheQR/admin/tables")
                .withParam("action", "update")
                .withParam("id", "1")
                .withParam("tenBan", "Bàn 02")
                .withParam("maCodeQR", "TABLE_01")
                .withParam("trangThai", "Trong");
        servlet.doPost(ctx.request, ctx.response);

        assertEquals(Boolean.TRUE, ctx.getRequestAttr("isEdit"));
        assertTrue(((String) ctx.getRequestAttr("errorMessage")).contains("đã tồn tại ở bàn khác"));
        verify(tableDao, never()).update(any());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C07 - TableServlet bắt lỗi khóa ngoại FK khi xóa bàn đã phát sinh hóa đơn")
    void tcC07_deleteTableWithInvoicesReportsForeignKeyError() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/tables", "/capheQR/admin/tables")
                .withParam("action", "delete")
                .withParam("id", "1");

        TableDao tableDao = mock(TableDao.class);
        doThrow(new RuntimeException("FK constraint violation")).when(tableDao).delete(1);

        TableServlet servlet = new TableServlet();
        ServletTestSupport.injectField(servlet, "tableDao", tableDao);
        servlet.doGet(ctx.request, ctx.response);

        assertEquals("Không thể xóa bàn này vì đã có lịch sử hóa đơn đặt món liên quan!",
                ctx.getSessionAttr("tableError"));
        assertEquals("/capheQR/admin/tables", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C08 - CustomerServlet chặn thêm khách hàng khi trùng SĐT hoặc sai regex")
    void tcC08_insertCustomerDuplicatePhoneRejected() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/customers", "/capheQR/admin/customers")
                .withParam("action", "insert")
                .withParam("hoTen", "Khách Trùng")
                .withParam("soDienThoai", "0900000010")
                .withParam("email", "")
                .withParam("trangThai", "HoatDong");

        CustomerDao customerDao = mock(CustomerDao.class);
        when(customerDao.findByPhone("0900000010")).thenReturn(new Customer());
        when(customerDao.findAll()).thenReturn(Collections.emptyList());

        CustomerServlet servlet = new CustomerServlet();
        ServletTestSupport.injectField(servlet, "customerDao", customerDao);
        servlet.doPost(ctx.request, ctx.response);

        assertEquals("Số điện thoại này đã được đăng ký bởi khách hàng khác!", ctx.getRequestAttr("errorMessage"));
        assertEquals("/admin/customers.jsp", ctx.getForwardedPath());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C09 - CustomerServlet cập nhật giữ nguyên SĐT chính khách hàng đó thành công")
    void tcC09_updateCustomerAllowsOwnPhone() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/customers", "/capheQR/admin/customers")
                .withParam("action", "update")
                .withParam("id", "5")
                .withParam("hoTen", "Nguyễn Thị B Mới")
                .withParam("soDienThoai", "0900000020")
                .withParam("email", "")
                .withParam("diemTichLuy", "80")
                .withParam("trangThai", "HoatDong");

        Customer self = new Customer("Nguyễn Thị B", "0900000020", null, 50, "HoatDong");
        self.setMaKhachHang(5);

        CustomerDao customerDao = mock(CustomerDao.class);
        when(customerDao.findById(5)).thenReturn(self);
        when(customerDao.findByPhone("0900000020")).thenReturn(self);

        CustomerServlet servlet = new CustomerServlet();
        ServletTestSupport.injectField(servlet, "customerDao", customerDao);
        servlet.doPost(ctx.request, ctx.response);

        verify(customerDao).update(self);
        assertEquals("Nguyễn Thị B Mới", self.getHoTen());
        assertEquals(80, self.getDiemTichLuy());
        assertEquals("/capheQR/admin/customers", ctx.getRedirectUrl());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C10 - EmployeeServlet bắt lỗi Unique constraint từ Hibernate khi thêm nhân viên trùng Email")
    void tcC10_insertEmployeeDuplicateEmailCatchesRootCause() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/employees", "/capheQR/admin/employees")
                .withParam("action", "insert")
                .withParam("hoTen", "Nhân Viên Mới")
                .withParam("email", "staff1@qrcoffee.com")
                .withParam("soDienThoai", "0900000030")
                .withParam("matKhau", "123456")
                .withParam("trangThai", "HoatDong")
                .withParam("maVaiTro", "NHANVIEN");

        UserDao userDao = mock(UserDao.class);
        RoleDao roleDao = mock(RoleDao.class);
        when(roleDao.findById("NHANVIEN")).thenReturn(new Role("NHANVIEN", "Nhân viên"));
        doThrow(new RuntimeException("Wrapper", new IllegalStateException("duplicate key violates unique email")))
                .when(userDao).create(any(User.class));
        when(userDao.findAll()).thenReturn(Collections.emptyList());
        when(roleDao.findAll()).thenReturn(Collections.emptyList());

        EmployeeServlet servlet = new EmployeeServlet();
        ServletTestSupport.injectField(servlet, "userDao", userDao);
        ServletTestSupport.injectField(servlet, "roleDao", roleDao);
        servlet.doPost(ctx.request, ctx.response);

        assertEquals("duplicate key violates unique email", ctx.getRequestAttr("errorMessage"));
        assertEquals("/admin/employees.jsp", ctx.getForwardedPath());
    }

    @Test
    @Tag("regression")
    @DisplayName("TC_C11 - EmployeeServlet bỏ trống mật khẩu khi cập nhật sẽ giữ nguyên mật khẩu cũ")
    void tcC11_updateEmployeeBlankPasswordPreservesExisting() throws Exception {
        ServletTestSupport ctx = new ServletTestSupport("/capheQR", "/admin/employees", "/capheQR/admin/employees")
                .withParam("action", "update")
                .withParam("id", "2")
                .withParam("hoTen", "Tên Đã Sửa")
                .withParam("email", "staff1@qrcoffee.com")
                .withParam("soDienThoai", "0900000030")
                .withParam("matKhau", "   ")
                .withParam("trangThai", "HoatDong")
                .withParam("maVaiTro", "NHANVIEN");

        User existing = new User("Tên Cũ", "staff1@qrcoffee.com", "0900000030", "oldSecret", "HoatDong",
                new Role("NHANVIEN", "Nhân viên"));
        existing.setMaNguoiDung(2);

        UserDao userDao = mock(UserDao.class);
        RoleDao roleDao = mock(RoleDao.class);
        when(userDao.findById(2)).thenReturn(existing);
        when(roleDao.findById("NHANVIEN")).thenReturn(new Role("NHANVIEN", "Nhân viên"));

        EmployeeServlet servlet = new EmployeeServlet();
        ServletTestSupport.injectField(servlet, "userDao", userDao);
        ServletTestSupport.injectField(servlet, "roleDao", roleDao);
        servlet.doPost(ctx.request, ctx.response);

        verify(userDao).update(existing);
        assertEquals("oldSecret", existing.getMatKhau());
        assertEquals("Tên Đã Sửa", existing.getHoTen());
        assertEquals("/capheQR/admin/employees", ctx.getRedirectUrl());
    }
}
