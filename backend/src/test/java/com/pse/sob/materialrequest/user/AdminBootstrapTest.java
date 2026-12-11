package com.pse.sob.materialrequest.user;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

class AdminBootstrapTest {

    private final BootstrapUserRepository users = mock(BootstrapUserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    @Test
    void bootstrapsWithNormalizedEmailAndEncodedPassword() {
        when(encoder.encode("test-password")).thenReturn("test-hash");

        runner("test-password").run(null);

        verify(users).createAdmin("Test Admin", "admin@example.test", "test-hash");
    }

    @Test
    void leavesTheExistingAdminAloneEvenIfTheBootstrapPasswordIsAbsent() {
        when(users.adminExists()).thenReturn(true);

        runner("").run(null);

        verify(users).adminExists();
        verifyNoInteractions(encoder);
    }

    @Test
    void requiresCredentialsForNewSchemas() {
        assertThatThrownBy(() -> runner("").run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_INITIAL_PASSWORD");
        verifyNoInteractions(encoder);
    }

    @Test
    void toleratesAnotherInstanceBootstrappingTheAdmin() {
        when(users.adminExists()).thenReturn(false, true);
        when(encoder.encode("test-password")).thenReturn("test-hash");
        doThrow(new DuplicateKeyException("duplicate admin slot"))
                .when(users).createAdmin("Test Admin", "admin@example.test", "test-hash");

        runner("test-password").run(null);
    }

    private AdminBootstrap runner(String password) {
        return new AdminBootstrap(users, encoder, " Test Admin ", " ADMIN@EXAMPLE.TEST ", password);
    }
}
