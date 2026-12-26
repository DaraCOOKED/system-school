package com.pse.sob.materialrequest.auth;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.pse.sob.materialrequest.common.BusinessException;
import java.sql.ResultSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.password.PasswordEncoder;

class TeacherPasswordServiceTest {
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final PasswordEncoder encoder = mock(PasswordEncoder.class);
    final TeacherPasswordService service = new TeacherPasswordService(jdbc, encoder);

    @Test void verifiesCurrentAndUpdatesOnlySignedInTeacher() {
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<String>>any(), eq("me@example.test")))
                .thenReturn(List.of("old-hash"));
        when(encoder.matches("current", "old-hash")).thenReturn(true);
        when(encoder.encode("new-password-123")).thenReturn("new-hash");
        service.change("me@example.test", "current", "new-password-123", "new-password-123");
        verify(jdbc).update(contains("must_change_password = FALSE"), eq("new-hash"), eq("me@example.test"));
    }

    @Test void rejectsWrongCurrentAndMismatch() {
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<String>>any(), eq("me@example.test")))
                .thenReturn(List.of("old-hash"));
        assertThatThrownBy(() -> service.change("me@example.test", "wrong", "new-password-123", "new-password-123"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.change("me@example.test", "current", "new-password-123", "different-pass"))
                .isInstanceOf(BusinessException.class);
        verify(jdbc, never()).update(anyString(), any(), any());
    }

    @Test void acceptsSixCharactersAndRejectsFive() {
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<String>>any(), eq("me@example.test")))
                .thenReturn(List.of("old-hash"));
        when(encoder.matches("current", "old-hash")).thenReturn(true);
        when(encoder.encode("abcdef")).thenReturn("new-hash");

        assertThatThrownBy(() -> service.change("me@example.test", "current", "abcde", "abcde"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("at least 6 characters");
        service.change("me@example.test", "current", "abcdef", "abcdef");

        verify(jdbc).update(contains("must_change_password = FALSE"), eq("new-hash"), eq("me@example.test"));
    }
}
