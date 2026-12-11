package com.pse.sob.materialrequest.common;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
class DashboardController {
    private final JdbcTemplate jdbc;

    DashboardController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/summary")
    Map<String, Integer> summary() {
        return Map.of(
                "pending", count("SELECT COUNT(*) FROM material_requests WHERE status = 'PENDING'"),
                "approved", count("SELECT COUNT(*) FROM material_requests WHERE status = 'APPROVED'"),
                "delayed", count("SELECT COUNT(*) FROM material_requests WHERE status = 'DELAYED'"),
                "rejected", count("SELECT COUNT(*) FROM material_requests WHERE status = 'REJECTED'"),
                "lowStock", count("SELECT COUNT(*) FROM materials WHERE active = TRUE AND stock_quantity <= low_stock_threshold"));
    }

    private int count(String sql) { return jdbc.queryForObject(sql, Integer.class); }
}
