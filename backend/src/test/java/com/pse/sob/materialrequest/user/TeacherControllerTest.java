package com.pse.sob.materialrequest.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

import com.pse.sob.materialrequest.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

class TeacherControllerTest {
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final PasswordEncoder encoder = mock(PasswordEncoder.class);
    final TeacherController controller = new TeacherController(jdbc, encoder, mock(TeacherAccountService.class));

    @Test void deleteRevokesAccessAndKeepsTheUserRowForHistory() {
        when(jdbc.update(contains("UPDATE users SET active = FALSE, deleted_at"), eq(9L))).thenReturn(1);
        controller.delete(9L);
        verify(jdbc).update(contains("role = 'TEACHER' AND deleted_at IS NULL"), eq(9L));
    }

    @Test void repeatedDeleteOrMissingTeacherIsNotReportedAsSuccess() {
        assertThatThrownBy(() -> controller.delete(9L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("Teacher not found");
    }

    @Test void manualResetAcceptsSixCharactersAndRejectsFive() {
        assertThatThrownBy(() -> controller.resetPassword(9L, new TeacherController.ResetPassword("abcde")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("at least 6 characters");
        verifyNoInteractions(jdbc);

        when(encoder.encode("abcdef")).thenReturn("new-hash");
        when(jdbc.update(contains("must_change_password = TRUE"), eq("new-hash"), eq(9L))).thenReturn(1);
        controller.resetPassword(9L, new TeacherController.ResetPassword("abcdef"));
        verify(jdbc).update(contains("must_change_password = TRUE"), eq("new-hash"), eq(9L));
    }
}
