package com.pse.sob.materialrequest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.bootstrap.admin-name=Test Administrator",
                "app.bootstrap.admin-email=ADMIN@EXAMPLE.TEST",
                "app.bootstrap.admin-initial-password=integration-only-password"
        })
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_TESTS", matches = "true")
class AdminBootstrapIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    @Test
    void migratesAnEmptyTestSchemaAndBootstrapsTheAdmin() throws Exception {
        assertThat(jdbc.queryForList("SHOW TABLES", String.class)).contains(
                "users", "materials", "material_requests", "material_request_items",
                "stock_movements", "email_notifications");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'", Integer.class))
                .isEqualTo(1);
        String hash = jdbc.queryForObject(
                "SELECT password_hash FROM users WHERE role = 'ADMIN' AND email = 'admin@example.test'",
                String.class);
        assertThat(encoder.matches("integration-only-password", hash)).isTrue();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1.1'
                """, Integer.class)).isZero();

        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/health"))
                    .GET()
                    .build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains("\"status\":\"UP\"");
        }
    }
}
