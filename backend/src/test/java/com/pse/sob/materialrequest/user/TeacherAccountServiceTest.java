package com.pse.sob.materialrequest.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.pse.sob.materialrequest.common.BusinessException;
import com.pse.sob.materialrequest.notification.TeacherWelcomeEmail;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

class TeacherAccountServiceTest {
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final PasswordEncoder encoder = mock(PasswordEncoder.class);
    final TeacherWelcomeEmail mail = mock(TeacherWelcomeEmail.class);
    final TeacherAccountService service = new TeacherAccountService(jdbc, encoder, mail);

    @Test void createsWithDistinctGeneratedPasswordAndSendsToEnteredAddress() {
        when(mail.available()).thenReturn(true);
        when(encoder.encode(anyString())).thenReturn("hash");
        when(jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class)).thenReturn(7L);
        assertThat(service.create(" Teacher ", " Teacher@Example.Test ")).isEqualTo(7L);
        assertThat(service.create(" Teacher ", " Teacher@Example.Test ")).isEqualTo(7L);
        var password = ArgumentCaptor.forClass(String.class);
        verify(encoder, times(2)).encode(password.capture());
        assertThat(password.getAllValues().get(0)).hasSizeGreaterThanOrEqualTo(12)
                .isNotEqualTo(password.getAllValues().get(1));
        verify(mail).send(eq("Teacher@Example.Test"), eq(password.getAllValues().get(0)));
        verify(jdbc, times(2)).update(contains("INSERT INTO users"), eq("Teacher"), eq("teacher@example.test"), eq("hash"));
    }

    @Test void rejectsDuplicateWithoutEmail() {
        when(mail.available()).thenReturn(true);
        when(encoder.encode(anyString())).thenReturn("hash");
        when(jdbc.update(anyString(), anyString(), anyString(), anyString())).thenThrow(new DuplicateKeyException("duplicate"));
        assertThatThrownBy(() -> service.create("Teacher", "teacher@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Email is already used");
        verify(mail, never()).send(anyString(), anyString());
    }

    @Test void rejectsUnavailableOrFailedDelivery() {
        assertThatThrownBy(() -> service.create("Teacher", "teacher@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("not configured");
        verifyNoInteractions(jdbc);
        when(mail.available()).thenReturn(true);
        when(encoder.encode(anyString())).thenReturn("hash");
        when(jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class)).thenReturn(7L);
        doThrow(new IllegalStateException("provider secret" )).when(mail).send(anyString(), anyString());
        assertThatThrownBy(() -> service.create("Teacher", "teacher@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageNotContaining("provider secret");
    }
}
