package com.pse.sob.materialrequest.request;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.access.AccessDeniedException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DecisionAuthorizationTest {
    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean RequestRepository repository() { return mock(RequestRepository.class); }
        @Bean RequestService service(RequestRepository repository, ApplicationEventPublisher events) {
            return new RequestService(repository, events);
        }
    }

    @Test void teachersCannotRunAnyDecisionThroughTheServiceProxy() {
        try (var context = new AnnotationConfigApplicationContext(Config.class)) {
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    "teacher@example.test", "", AuthorityUtils.createAuthorityList("ROLE_TEACHER")));
            var service = context.getBean(RequestService.class);
            assertThatThrownBy(() -> service.approve(7, "teacher@example.test", LocalDateTime.now().plusDays(1), null))
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.delay(7, "teacher@example.test", "Waiting", LocalDate.now().plusDays(1)))
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.reject(7, "teacher@example.test", "Cannot fulfill"))
                    .isInstanceOf(AccessDeniedException.class);
            verifyNoInteractions(context.getBean(RequestRepository.class));
        } finally { SecurityContextHolder.clearContext(); }
    }
}
