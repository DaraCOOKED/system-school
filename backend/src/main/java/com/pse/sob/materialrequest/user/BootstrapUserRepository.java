package com.pse.sob.materialrequest.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class BootstrapUserRepository {

    private final JdbcTemplate jdbc;

    BootstrapUserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    boolean adminExists() {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM users WHERE admin_slot = 1)", Boolean.class));
    }

    void createAdmin(String fullName, String email, String passwordHash) {
        jdbc.update("""
                INSERT INTO users (full_name, email, password_hash, role)
                VALUES (?, ?, ?, 'ADMIN')
                """, fullName, email, passwordHash);
    }
}
