package com.pse.sob.materialrequest.notification;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResendEmailClientTest {
    @Test void usesResendRestContractAndStableIdempotencyHeader() {
        var settings = new EmailSettings("RESEND", "", "test-key", "", "demo@example.test", true, "", "", "", "SoB Administration", "dara.somnang.dev@gmail.com", mock(Environment.class));
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var client = new ResendEmailClient(settings, builder);
        server.expect(requestTo("https://api.resend.com/emails")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(header("Idempotency-Key", "stable-key"))
                .andExpect(content().json("{\"text\":\"Hello\"}"))
                .andRespond(withSuccess("{\"id\":\"provider-id\"}", MediaType.APPLICATION_JSON));
        assertThat(client.send("{\"text\":\"Hello\"}", "stable-key")).isEqualTo("provider-id");
        server.verify();
    }

    @Test void refusesLiveDevelopmentRecipientsAndMissingTestRecipient() {
        assertThatThrownBy(() -> new EmailSettings("RESEND", "", "key", "School <admin@pse.test>", "", false, "", "", "", "SoB Administration", "dara.somnang.dev@gmail.com", mock(Environment.class)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new EmailSettings("RESEND", "", "key", "", "", true, "", "", "", "SoB Administration", "dara.somnang.dev@gmail.com", mock(Environment.class)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test void explicitResendModeOverridesLegacyLogAndRequiresCredentials() {
        assertThat(EmailSettings.resolveMode("RESEND", "LOG", "key")).isEqualTo("RESEND");
        assertThatThrownBy(() -> new EmailSettings("RESEND", "LOG", "", "", "demo@example.test", true, "", "", "", "SoB Administration", "dara.somnang.dev@gmail.com", mock(Environment.class)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> EmailSettings.resolveMode("", "", "key"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> EmailSettings.resolveMode("", "LOG", "key"))
                .isInstanceOf(IllegalStateException.class);
    }
}
