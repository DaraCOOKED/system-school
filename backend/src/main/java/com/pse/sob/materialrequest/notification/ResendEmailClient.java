package com.pse.sob.materialrequest.notification;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class ResendEmailClient {
    private final RestClient client;
    private final EmailSettings settings;

    @org.springframework.beans.factory.annotation.Autowired
    ResendEmailClient(EmailSettings settings) {
        this(settings, RestClient.builder().requestFactory(factory()));
    }

    ResendEmailClient(EmailSettings settings, RestClient.Builder builder) {
        this.settings = settings;
        this.client = builder.baseUrl("https://api.resend.com").build();
    }

    private static JdkClientHttpRequestFactory factory() {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(15));
        return factory;
    }

    String send(String payload, String key) {
        var response = client.post().uri("/emails")
                .header("Authorization", "Bearer " + settings.apiKey)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON).body(payload)
                .retrieve().body(Map.class);
        if (response == null || !(response.get("id") instanceof String id) || id.isBlank()) {
            throw new IllegalStateException("Provider did not return a message identifier.");
        }
        return id;
    }
}
