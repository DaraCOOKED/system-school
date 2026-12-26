package com.pse.sob.materialrequest.auth;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class AccountRepository {
    private final JdbcTemplate jdbc;

    AccountRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Credentials> credentials(String email) {
        List<Credentials> rows = jdbc.query("""
                SELECT id, full_name, email, role, password_hash, active,
                       failed_login_attempts, locked_until, must_change_password
                FROM users WHERE email = ?
                """, (row, index) -> new Credentials(
                row.getLong("id"), row.getString("full_name"), row.getString("email"),
                row.getString("role"), row.getString("password_hash"), row.getBoolean("active"),
                row.getInt("failed_login_attempts"), row.getBoolean("must_change_password"), row.getTimestamp("locked_until") == null
                        ? null : row.getTimestamp("locked_until").toInstant()), email);
        return rows.stream().findFirst();
    }

    void failed(long id, int attempts, Instant lockedUntil) {
        jdbc.update("UPDATE users SET failed_login_attempts = ?, locked_until = ? WHERE id = ?",
                attempts, lockedUntil == null ? null : java.sql.Timestamp.from(lockedUntil), id);
    }

    void clearFailures(long id) {
        jdbc.update("UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE id = ?", id);
    }

    record Credentials(long id, String name, String email, String role, String hash,
                       boolean active, int attempts, boolean mustChangePassword, Instant lockedUntil) {
        Account account() { return new Account(id, name, email, role, mustChangePassword); }
    }
}
