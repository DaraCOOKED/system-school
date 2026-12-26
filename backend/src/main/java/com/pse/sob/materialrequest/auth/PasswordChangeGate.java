package com.pse.sob.materialrequest.auth;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Restricts temporary-password sessions, including sessions opened before an admin resend. */
public class PasswordChangeGate extends OncePerRequestFilter {
    private final JdbcTemplate jdbc;

    public PasswordChangeGate(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (!path.startsWith("/api/") || path.equals("/api/health")
                || path.equals("/api/auth/csrf") || path.equals("/api/auth/me")
                || path.equals("/api/auth/login") || path.equals("/api/admin/auth/login")
                || path.equals("/api/auth/logout") || path.equals("/api/account/password")
                || auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(authority -> authority.getAuthority().equals("ROLE_TEACHER"))) {
            chain.doFilter(request, response);
            return;
        }
        var rows = jdbc.query("""
                SELECT must_change_password FROM users
                WHERE email = ? AND role = 'TEACHER' AND active = TRUE
                """, (row, index) -> row.getBoolean(1), auth.getName());
        if (rows.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        if (rows.getFirst()) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"code\":\"PASSWORD_CHANGE_REQUIRED\",\"detail\":\"Change your password before continuing.\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
