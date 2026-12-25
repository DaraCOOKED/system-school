package com.pse.sob.materialrequest.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

class TeacherEmailPolicyTest {
    final Environment environment = mock(Environment.class);

    @Test void productionAcceptsOnlyPseDomain() {
        when(environment.acceptsProfiles(any(Profiles.class))).thenReturn(true);
        var policy = new TeacherEmailPolicy(environment, "owner@gmail.com");
        assertThat(policy.allows("Teacher@PSE.NGO")).isTrue();
        assertThat(policy.allows("teacher@sub.pse.ngo")).isFalse();
        assertThat(policy.allows("owner@gmail.com")).isFalse();
        assertThat(policy.allows("teacher@pse.ngo.evil.test")).isFalse();
        assertThat(policy.allows("bad@@pse.ngo")).isFalse();
    }

    @Test void testingAcceptsOnlyExactAllowlistedAddresses() {
        var policy = new TeacherEmailPolicy(environment, " Teacher.One@gmail.com , teacher.two@example.test ");
        assertThat(policy.allows("teacher.one@gmail.com")).isTrue();
        assertThat(policy.allows("TEACHER.TWO@example.test")).isTrue();
        assertThat(policy.allows("other@gmail.com")).isFalse();
        assertThat(policy.allows("teacher@pse.ngo")).isFalse();
    }
}
