package com.pse.sob.materialrequest.user;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
class TeacherEmailPolicy {
    private final boolean production;
    private final Set<String> testAddresses;

    TeacherEmailPolicy(Environment environment,
            @Value("${TEACHER_TEST_EMAIL_ALLOWLIST:}") String allowlist) {
        production = environment.acceptsProfiles(Profiles.of("prod"));
        testAddresses = Arrays.stream(allowlist.split(","))
                .map(String::strip).filter(value -> !value.isEmpty())
                .map(value -> value.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    boolean allows(String email) {
        String address = email.strip().toLowerCase(Locale.ROOT);
        return production ? address.matches("[^@\\s]+@pse\\.ngo") : testAddresses.contains(address);
    }
}
