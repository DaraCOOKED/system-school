package com.pse.sob.materialrequest.request;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import com.pse.sob.materialrequest.common.BusinessException;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = {"app.bootstrap.admin-name=Test Administrator",
        "app.bootstrap.admin-email=admin@example.test", "app.bootstrap.admin-initial-password=integration-only-password",
        "MAIL_MODE=LOG"})
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_TESTS", matches = "true")
class DecisionWorkflowIntegrationTest {
    @Autowired RequestService service;
    @Autowired JdbcTemplate jdbc;
    static final ZoneId ZONE = ZoneId.of("Asia/Phnom_Penh");

    void admin() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin@example.test", "", AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
    }
    long material(int stock) {
        String name = "Integration " + UUID.randomUUID();
        jdbc.update("INSERT INTO materials(name, unit, stock_quantity, low_stock_threshold) VALUES (?, 'piece', ?, 0)", name, stock);
        return jdbc.queryForObject("SELECT id FROM materials WHERE name = ?", Long.class, name);
    }
    long request(long material, int quantity) {
        return service.submit(new RequestInput("Teacher", "School of Business (SoB)", null, null,
                List.of(new RequestInput.Item(material, quantity))), "admin@example.test").id();
    }
    int stock(long id) { return jdbc.queryForObject("SELECT stock_quantity FROM materials WHERE id = ?", Integer.class, id); }

    @Test void delayThenApprovalPersistsSeparateNotificationsAndEmailSnapshot() {
        admin();
        try {
            long material = material(0), id = request(material, 8);
            service.delay(id, "admin@example.test", "Awaiting supplier", LocalDate.now(ZONE).plusDays(2));
            assertThat(stock(material)).isZero();
            assertThatThrownBy(() -> service.approve(id, "admin@example.test", LocalDateTime.now(ZONE).plusDays(3), "Side door"))
                    .isInstanceOf(BusinessException.class);
            assertThat(jdbc.queryForObject("SELECT status FROM material_requests WHERE id = ?", String.class, id)).isEqualTo("DELAYED");
            // Test fixture restock; application restocks use their own locked transaction and movement.
            jdbc.update("UPDATE materials SET stock_quantity = 10 WHERE id = ?", material);
            service.approve(id, "admin@example.test", LocalDateTime.now(ZONE).plusDays(3), " Side door ");
            assertThat(stock(material)).isEqualTo(2);
            assertThat(jdbc.queryForObject("SELECT approval_instructions FROM material_requests WHERE id = ?", String.class, id)).isEqualTo("Side door");
            assertThat(jdbc.queryForObject("SELECT requester_email FROM material_requests WHERE id = ?", String.class, id)).isEqualTo("admin@example.test");
            assertThat(jdbc.queryForList("SELECT notification_type FROM email_notifications WHERE request_id = ? ORDER BY id", String.class, id))
                    .containsExactly("DELAYED", "APPROVED");
        } finally { SecurityContextHolder.clearContext(); }
    }

    @Test void competingApprovalsDeductOnlyOnceAndRejectionLeavesStockAlone() throws Exception {
        long material = material(10), id = request(material, 4);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var task = (java.util.concurrent.Callable<Boolean>) () -> {
                admin(); start.await();
                try { service.approve(id, "admin@example.test", LocalDateTime.now(ZONE).plusDays(1)); return true; }
                catch (BusinessException conflict) { assertThat(conflict.getMessage()).contains("already decided"); return false; }
                finally { SecurityContextHolder.clearContext(); }
            };
            var one = executor.submit(task); var two = executor.submit(task); start.countDown();
            assertThat(List.of(one.get(), two.get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(stock(material)).isEqualTo(6);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE material_id = ?", Integer.class, material)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM email_notifications WHERE request_id = ?", Integer.class, id)).isEqualTo(1);
        admin();
        try {
            long rejected = request(material, 20);
            service.reject(rejected, "admin@example.test", "Cannot fulfill request");
            assertThat(stock(material)).isEqualTo(6);
        } finally { SecurityContextHolder.clearContext(); }
    }
}
