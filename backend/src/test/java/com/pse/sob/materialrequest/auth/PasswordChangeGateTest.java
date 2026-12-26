package com.pse.sob.materialrequest.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class PasswordChangeGateTest {
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final PasswordChangeGate gate = new PasswordChangeGate(jdbc);

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    private void teacher() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "teacher@example.test", null, List.of(new SimpleGrantedAuthority("ROLE_TEACHER"))));
    }

    @Test void temporaryPasswordBlocksRequestsButAllowsOwnPasswordChange() throws Exception {
        teacher();
        when(jdbc.query(contains("must_change_password"), org.mockito.ArgumentMatchers.<RowMapper<Boolean>>any(), eq("teacher@example.test")))
                .thenReturn(List.of(true));
        var request = new MockHttpServletRequest("GET", "/api/materials");
        var response = new MockHttpServletResponse();
        gate.doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("PASSWORD_CHANGE_REQUIRED");
        var change = new MockHttpServletResponse();
        gate.doFilter(new MockHttpServletRequest("POST", "/api/account/password"), change, new MockFilterChain());
        assertThat(change.getStatus()).isEqualTo(200);
    }

    @Test void changedPasswordAllowsRequestsAndAdminDoesNotUseTeacherGate() throws Exception {
        teacher();
        when(jdbc.query(contains("must_change_password"), org.mockito.ArgumentMatchers.<RowMapper<Boolean>>any(), eq("teacher@example.test")))
                .thenReturn(List.of(false));
        var response = new MockHttpServletResponse();
        gate.doFilter(new MockHttpServletRequest("GET", "/api/materials"), response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(200);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin@example.test", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        gate.doFilter(new MockHttpServletRequest("GET", "/api/admin/teachers"), new MockHttpServletResponse(), new MockFilterChain());
        verify(jdbc, times(1)).query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<Boolean>>any(), anyString());
    }
}
