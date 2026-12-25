package com.pse.sob.materialrequest.user;

import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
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
    private final TeacherAccountService accounts;

    TeacherController(JdbcTemplate jdbc, PasswordEncoder passwords, TeacherAccountService accounts) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.accounts = accounts;
    }

    record NewTeacher(@NotBlank @Size(max = 255) String fullName,
                      @NotBlank @Email @Size(max = 254) String email) {}
    record Status(boolean active) {}
    record ResetPassword(@NotBlank String password) {}

    @GetMapping
    List<Map<String, Object>> list(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) throw invalid("Invalid page or size.");
        return jdbc.queryForList("""
                SELECT id, full_name, email, active, created_at FROM users
                WHERE role = 'TEACHER' AND deleted_at IS NULL ORDER BY id DESC LIMIT ? OFFSET ?
                """, size, page * size);
    }

    @PostMapping
    Map<String, Object> create(@Valid @RequestBody NewTeacher input) {
        return Map.of("id", accounts.create(input.fullName(), input.email()));
    }

    @PostMapping("/{id}/resend-credentials")
    void resendCredentials(@PathVariable long id) { accounts.resend(id); }

    @DeleteMapping("/{id}")
    void delete(@PathVariable long id) {
        int updated = jdbc.update("""
                UPDATE users SET active = FALSE, deleted_at = UTC_TIMESTAMP(6)
                WHERE id = ? AND role = 'TEACHER' AND deleted_at IS NULL
                """, id);
        if (updated == 0) throw missing();
    }

    @PatchMapping("/{id}")
    void status(@PathVariable long id, @Valid @RequestBody Status input) {
        int updated = jdbc.update("UPDATE users SET active = ? WHERE id = ? AND role = 'TEACHER' AND deleted_at IS NULL",
                input.active(), id);
        if (updated == 0) throw missing();
    }

    @PostMapping("/{id}/reset-password")
    void resetPassword(@PathVariable long id, @Valid @RequestBody ResetPassword input) {
        checkPassword(input.password());
        int updated = jdbc.update("""
                UPDATE users SET password_hash = ?, must_change_password = TRUE, failed_login_attempts = 0, locked_until = NULL
                WHERE id = ? AND role = 'TEACHER' AND deleted_at IS NULL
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
