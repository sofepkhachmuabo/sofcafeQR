package utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JpaUtilsConfig - Kiểm tra nạp cấu hình DB an toàn từ Env & Properties")
class JpaUtilsConfigTest {

    @Test
    @Tag("smoke")
    @DisplayName("Ưu tiên biến môi trường DB_URL, DB_USER, DB_PASSWORD cao hơn db.local.properties")
    void envVarsShouldOverridePropertiesFile() {
        Map<String, String> env = Map.of(
                "DB_URL", "jdbc:postgresql://env-host:5432/env_db",
                "DB_USER", "env_user",
                "DB_PASSWORD", "env_pass"
        );
        Properties props = new Properties();
        props.setProperty("db.url", "jdbc:postgresql://file-host:5432/file_db");
        props.setProperty("db.user", "file_user");
        props.setProperty("db.password", "file_pass");

        Map<String, String> resolved = JpaUtils.resolvePersistenceOverrides(env::get, props);

        assertEquals("jdbc:postgresql://env-host:5432/env_db", resolved.get("jakarta.persistence.jdbc.url"));
        assertEquals("jdbc:postgresql://env-host:5432/env_db", resolved.get("hibernate.connection.url"));
        assertEquals("env_user", resolved.get("jakarta.persistence.jdbc.user"));
        assertEquals("env_user", resolved.get("hibernate.connection.username"));
        assertEquals("env_pass", resolved.get("jakarta.persistence.jdbc.password"));
        assertEquals("env_pass", resolved.get("hibernate.connection.password"));
    }

    @Test
    @DisplayName("Fallback sang db.local.properties khi biến môi trường vắng mặt hoặc rỗng")
    void propertiesFileUsedWhenEnvVarsMissingOrBlank() {
        Map<String, String> env = Map.of("DB_URL", "   ");
        Properties props = new Properties();
        props.setProperty("db.url", "jdbc:postgresql://local-db:5432/capheqr");
        props.setProperty("db.user", "local_user");
        props.setProperty("db.password", "local_secret");

        Map<String, String> resolved = JpaUtils.resolvePersistenceOverrides(env::get, props);

        assertEquals("jdbc:postgresql://local-db:5432/capheqr", resolved.get("jakarta.persistence.jdbc.url"));
        assertEquals("local_user", resolved.get("jakarta.persistence.jdbc.user"));
        assertEquals("local_secret", resolved.get("jakarta.persistence.jdbc.password"));
        assertEquals("local_user", resolved.get("hibernate.connection.username"));
    }

    @Test
    @DisplayName("Trả về map rỗng khi cả env và file cấu hình đều không có giá trị")
    void returnsEmptyMapWhenNoOverridesProvided() {
        Map<String, String> resolved = JpaUtils.resolvePersistenceOverrides(k -> null, new Properties());
        assertTrue(resolved.isEmpty());
    }
}
