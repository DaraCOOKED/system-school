package com.pse.sob.materialrequest.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.pse.sob.materialrequest.common.BusinessException;
import com.pse.sob.materialrequest.notification.TeacherWelcomeEmail;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.password.PasswordEncoder;

class TeacherAccountServiceTest {
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final PasswordEncoder encoder = mock(PasswordEncoder.class);
    final TeacherWelcomeEmail mail = mock(TeacherWelcomeEmail.class);
    final TeacherEmailPolicy policy = mock(TeacherEmailPolicy.class);
    final TeacherAccountService service = new TeacherAccountService(jdbc, encoder, mail, policy);

    void deliveryReady(String email) {
        when(mail.available()).thenReturn(true);
        when(policy.allows(email)).thenReturn(true);
        when(encoder.encode(anyString())).thenReturn("hash");
    }

    @Test void createsWithDistinctGeneratedPasswordAndSendsToEnteredAddress() {
        deliveryReady(" Teacher@Example.Test ");
        when(jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class)).thenReturn(7L);
        assertThat(service.create(" Teacher ", " Teacher@Example.Test ")).isEqualTo(7L);
        assertThat(service.create(" Teacher ", " Teacher@Example.Test ")).isEqualTo(7L);
        var password = ArgumentCaptor.forClass(String.class);
        verify(encoder, times(2)).encode(password.capture());
        assertThat(password.getAllValues().get(0)).hasSizeGreaterThanOrEqualTo(12)
                .isNotEqualTo(password.getAllValues().get(1));
        verify(mail).send(eq("Teacher"), eq("Teacher@Example.Test"), eq(password.getAllValues().get(0)));
        verify(jdbc, times(2)).update(contains("INSERT INTO users"), eq("Teacher"), eq("teacher@example.test"), eq("hash"));
    }

    @Test void rejectsDuplicateAndUnauthorizedAddressWithoutEmail() {
        assertThatThrownBy(() -> service.create("Teacher", "other@gmail.com"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("not authorized");
        verifyNoInteractions(jdbc, mail);
        deliveryReady("teacher@example.test");
        when(jdbc.update(anyString(), anyString(), anyString(), anyString())).thenThrow(new DuplicateKeyException("duplicate"));
        assertThatThrownBy(() -> service.create("Teacher", "teacher@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Email is already used");
        verify(mail, never()).send(anyString(), anyString(), anyString());
    }

    @Test void rejectsUnavailableOrFailedDeliveryWithoutLeakingProviderDetails() {
        when(policy.allows("teacher@example.test")).thenReturn(true);
        assertThatThrownBy(() -> service.create("Teacher", "teacher@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("requires a configured");
        verifyNoInteractions(jdbc);
        deliveryReady("teacher@example.test");
        when(jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class)).thenReturn(7L);
        doThrow(new IllegalStateException("provider secret" )).when(mail).send(anyString(), anyString(), anyString());
        assertThatThrownBy(() -> service.create("Teacher", "teacher@example.test"))
                .isInstanceOf(BusinessException.class).hasMessageNotContaining("provider secret");
    }

    @Test void resendReplacesHashAndSendsFreshPasswordOnlyToStoredEmail() {
        deliveryReady("teacher@example.test");
        when(jdbc.query(contains("SELECT full_name, email FROM users"), org.mockito.ArgumentMatchers.<RowMapper<TeacherAccountService.TeacherIdentity>>any(), eq(9L)))
                .thenReturn(List.of(new TeacherAccountService.TeacherIdentity("Teacher", "teacher@example.test")));
        service.resend(9L);
        var password = ArgumentCaptor.forClass(String.class);
        verify(encoder).encode(password.capture());
        verify(jdbc).update(contains("must_change_password = TRUE"), eq("hash"), eq(9L));
        verify(mail).send("Teacher", "teacher@example.test", password.getValue());
    }

    @Test void resendRejectsMissingTeacher() {
        when(mail.available()).thenReturn(true);
        when(jdbc.query(contains("SELECT full_name, email FROM users"), org.mockito.ArgumentMatchers.<RowMapper<TeacherAccountService.TeacherIdentity>>any(), eq(9L)))
                .thenReturn(List.of());
        assertThatThrownBy(() -> service.resend(9L)).isInstanceOf(BusinessException.class);
        verify(mail, never()).send(anyString(), anyString(), anyString());
    }

    @Test void resendProviderFailureIsReportedWithoutSecret() {
        deliveryReady("teacher@example.test");
        when(jdbc.query(contains("SELECT full_name, email FROM users"), org.mockito.ArgumentMatchers.<RowMapper<TeacherAccountService.TeacherIdentity>>any(), eq(9L)))
                .thenReturn(List.of(new TeacherAccountService.TeacherIdentity("Teacher", "teacher@example.test")));
        doThrow(new IllegalStateException("provider secret")).when(mail).send(anyString(), anyString(), anyString());
        assertThatThrownBy(() -> service.resend(9L))
                .isInstanceOf(BusinessException.class).hasMessageNotContaining("provider secret");
        verify(jdbc).update(contains("must_change_password = TRUE"), anyString(), eq(9L));
    }
}
