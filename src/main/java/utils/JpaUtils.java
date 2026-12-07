package utils;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

/**
 * Lớp tiện ích quản lý kết nối và cung cấp EntityManager cho dự án sử dụng JPA / Hibernate.
 */
public class JpaUtils {
    private static volatile EntityManagerFactory factory;
    private static final String LOCAL_DB_CONFIG = "db.local.properties";

    /**
     * Tổng hợp cấu hình DB override theo thứ tự ưu tiên:
     * Biến môi trường (DB_URL, DB_USER, DB_PASSWORD) -> db.local.properties -> fallback persistence.xml.
     */
    static Map<String, String> resolvePersistenceOverrides(
            Function<String, String> envLookup,
            Properties localProps) {
        Map<String, String> overrides = new HashMap<>();

        String url = firstNonBlank(
                envLookup != null ? envLookup.apply("DB_URL") : null,
                localProps != null ? localProps.getProperty("db.url") : null
        );
        String user = firstNonBlank(
                envLookup != null ? envLookup.apply("DB_USER") : null,
                localProps != null ? localProps.getProperty("db.user") : null
        );
        String password = firstNonBlank(
                envLookup != null ? envLookup.apply("DB_PASSWORD") : null,
                localProps != null ? localProps.getProperty("db.password") : null
        );

        if (url != null) {
            overrides.put("jakarta.persistence.jdbc.url", url);
            overrides.put("hibernate.connection.url", url);
        }
        if (user != null) {
            overrides.put("jakarta.persistence.jdbc.user", user);
            overrides.put("hibernate.connection.username", user);
        }
        if (password != null) {
            overrides.put("jakarta.persistence.jdbc.password", password);
            overrides.put("hibernate.connection.password", password);
        }
        return overrides;
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return null;
    }

    private static Properties loadLocalDbProperties() {
        Properties props = new Properties();
        try (InputStream is = JpaUtils.class.getClassLoader().getResourceAsStream(LOCAL_DB_CONFIG)) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ex) {
            System.err.println("Không thể đọc cấu hình DB cục bộ (" + LOCAL_DB_CONFIG + "): " + ex.getMessage());
        }
        return props;
    }

    private static synchronized EntityManagerFactory getFactory() {
        if (factory == null || !factory.isOpen()) {
            try {
                // Nạp cấu hình kết nối DB an toàn từ biến môi trường hoặc db.local.properties
                Map<String, String> overrides = resolvePersistenceOverrides(System::getenv, loadLocalDbProperties());
                factory = overrides.isEmpty()
                        ? Persistence.createEntityManagerFactory("CoffeeShopPU")
                        : Persistence.createEntityManagerFactory("CoffeeShopPU", overrides);

                // Tự động nâng cấp kiểu dữ liệu cột HinhAnh sang TEXT để chứa ảnh Base64 / URL lớn
                try (EntityManager em = factory.createEntityManager()) {
                    em.getTransaction().begin();
                    try {
                        em.createNativeQuery("ALTER TABLE NguoiDung ALTER COLUMN HinhAnh TYPE TEXT").executeUpdate();
                    } catch (Exception ignored) {}
                    try {
                        em.createNativeQuery("ALTER TABLE SanPham ALTER COLUMN HinhAnh TYPE TEXT").executeUpdate();
                    } catch (Exception ignored) {}
                    em.getTransaction().commit();
                } catch (Exception ex) {
                    System.out.println("Tự động chuyển kiểu dữ liệu cột HinhAnh: " + ex.getMessage());
                }
            } catch (Throwable ex) {
                System.err.println("Khởi tạo EntityManagerFactory thất bại: " + ex.getMessage());
                ex.printStackTrace();
                throw new RuntimeException("Không thể khởi tạo kết nối cơ sở dữ liệu: " + ex.getMessage(), ex);
            }
        }
        return factory;
    }

    /**
     * Tạo và trả về một EntityManager mới.
     * Cần đóng (close) EntityManager sau khi hoàn thành phiên làm việc với Database để giải phóng tài nguyên.
     *
     * @return EntityManager đối tượng dùng để thực hiện các thao tác CRUD.
     */
    public static EntityManager getEntityManager() {
        return getFactory().createEntityManager();
    }

    /**
     * Giải phóng tài nguyên của EntityManagerFactory khi đóng ứng dụng.
     */
    public static void shutdown() {
        if (factory != null && factory.isOpen()) {
            factory.close();
        }
    }
}
