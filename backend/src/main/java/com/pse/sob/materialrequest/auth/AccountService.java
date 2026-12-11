package com.pse.sob.materialrequest.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class AccountService implements UserDetailsService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;

    AccountService(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var row = accounts.credentials(username.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        boolean unlocked = row.lockedUntil() == null || !row.lockedUntil().isAfter(Instant.now());
        return new User(row.email(), row.hash(), row.active(), true, true, unlocked,
                java.util.List.of(new SimpleGrantedAuthority("ROLE_" + row.role())));
    }

    Account signIn(String email, String password, boolean adminOnly) {
        var normalized = email.strip().toLowerCase(Locale.ROOT);
        var row = accounts.credentials(normalized).orElse(null);
        if (row == null) {
            passwords.matches(password, "$2a$10$D5l6WORq5dfMnMYtzwXRPejTKvPqcvZqCsFhoDzIPydzPni/LcR6u");
            throw new BadCredentialsException("Invalid credentials");
        }
        if (!row.active() || (row.lockedUntil() != null && row.lockedUntil().isAfter(Instant.now()))
                || !passwords.matches(password, row.hash()) || (adminOnly && !row.role().equals("ADMIN"))) {
            int attempts = row.lockedUntil() != null && !row.lockedUntil().isAfter(Instant.now())
                    ? 1 : row.attempts() + 1;
            accounts.failed(row.id(), attempts, attempts >= 5 ? Instant.now().plus(Duration.ofMinutes(15)) : null);
            throw new BadCredentialsException("Invalid credentials");
        }
        accounts.clearFailures(row.id());
        return row.account();
    }

    Account current(String email) {
        var row = accounts.credentials(email).orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!row.active()) throw new BadCredentialsException("Invalid credentials");
        return row.account();
    }
}
