package com.pse.sob.materialrequest.user;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.pse.sob.materialrequest.common.BusinessException;

@RestController
@RequestMapping("/api/admin/teachers")
class TeacherController {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;

    TeacherController(JdbcTemplate jdbc, PasswordEncoder passwords) {
        this.jdbc = jdbc;
        this.passwords = passwords;
    }

    record NewTeacher(@NotBlank @Size(max = 255) String fullName,
                      @NotBlank @Email String email,
                      @NotBlank String password) {}
    record Status(boolean active) {}
    record ResetPassword(@NotBlank String password) {}

    @GetMapping
    List<Map<String, Object>> list(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) throw invalid("Invalid page or size.");
        return jdbc.queryForList("""
                SELECT id, full_name, email, active, created_at FROM users
                WHERE role = 'TEACHER' ORDER BY id DESC LIMIT ? OFFSET ?
                """, size, page * size);
    }

    @PostMapping
    @Transactional
    Map<String, Object> create(@Valid @RequestBody NewTeacher input) {
        checkPassword(input.password());
        try {
            jdbc.update("""
                    INSERT INTO users (full_name, email, password_hash, role, active)
                    VALUES (?, ?, ?, 'TEACHER', TRUE)
                    """, input.fullName().strip(), input.email().strip().toLowerCase(Locale.ROOT),
                    passwords.encode(input.password()));
        } catch (DuplicateKeyException error) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED", "Email is already used.");
        }
        return Map.of("id", jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
    }

    @PatchMapping("/{id}")
    void status(@PathVariable long id, @Valid @RequestBody Status input) {
        int updated = jdbc.update("UPDATE users SET active = ? WHERE id = ? AND role = 'TEACHER'",
                input.active(), id);
        if (updated == 0) throw missing();
    }

    @PostMapping("/{id}/reset-password")
    void resetPassword(@PathVariable long id, @Valid @RequestBody ResetPassword input) {
        checkPassword(input.password());
        int updated = jdbc.update("""
                UPDATE users SET password_hash = ?, failed_login_attempts = 0, locked_until = NULL
                WHERE id = ? AND role = 'TEACHER'
                """, passwords.encode(input.password()), id);
        if (updated == 0) throw missing();
    }

    private void checkPassword(String password) {
        if (password.length() < 12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw invalid("Password must be at least 12 characters and at most 72 bytes.");
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    private BusinessException missing() {
        return new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Teacher not found.");
    }
}
