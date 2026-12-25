package com.pse.sob.materialrequest.user;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class TeacherEmailPolicyTest {
    @Test void unrestrictedModeAcceptsValidCommonDomains() {
        var policy = new TeacherEmailPolicy("");
        assertThat(policy.allows("teacher@gmail.com")).isTrue();
        assertThat(policy.allows("teacher@outlook.com")).isTrue();
        assertThat(policy.allows("Teacher@PSE.NGO")).isTrue();
        assertThat(policy.allows("bad@@pse.ngo")).isFalse();
        assertThat(policy.allows("teacher@pse.ngo.evil.test")).isTrue();
    }

    @Test void optionalDomainListCanRestrictFutureProductionRecipients() {
        var policy = new TeacherEmailPolicy(" pse.ngo, school.example ");
        assertThat(policy.allows("teacher@pse.ngo")).isTrue();
        assertThat(policy.allows("teacher@school.example")).isTrue();
        assertThat(policy.allows("teacher@gmail.com")).isFalse();
        assertThat(policy.allows("teacher@sub.pse.ngo")).isFalse();
    }
}
