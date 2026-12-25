package com.pse.sob.materialrequest.user;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class TeacherEmailPolicy {
    private final Set<String> allowedDomains;

    TeacherEmailPolicy(@Value("${TEACHER_ALLOWED_EMAIL_DOMAINS:}") String domains) {
        allowedDomains = Arrays.stream(domains.split(","))
                .map(String::strip).filter(value -> !value.isEmpty())
                .map(value -> value.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    boolean allows(String email) {
        String address = email.strip().toLowerCase(Locale.ROOT);
        if (!address.matches("[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")) return false;
        String domain = address.substring(address.lastIndexOf('@') + 1);
        return allowedDomains.isEmpty() || allowedDomains.contains(domain);
    }
}
