package com.pse.sob.materialrequest.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class AuthController {
    private final AccountService accounts;
    private final SecurityContextRepository contexts;

    AuthController(AccountService accounts, SecurityContextRepository contexts) {
        this.accounts = accounts;
        this.contexts = contexts;
    }

    record Login(@NotBlank String email, @NotBlank String password) {}

    record CsrfResponse(String token) {}

    @GetMapping("/auth/csrf")
    CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getToken());
    }

    @PostMapping("/auth/login")
    Account login(@Valid @RequestBody Login input, HttpServletRequest request, HttpServletResponse response) {
        return signIn(input, false, request, response);
    }

    @PostMapping("/admin/auth/login")
    Account adminLogin(@Valid @RequestBody Login input, HttpServletRequest request, HttpServletResponse response) {
        return signIn(input, true, request, response);
    }

    private Account signIn(Login input, boolean admin, HttpServletRequest request, HttpServletResponse response) {
        Account account = accounts.signIn(input.email(), input.password(), admin);
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        Authentication auth = new UsernamePasswordAuthenticationToken(
                account.email(), null, java.util.List.of(
                        new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + account.role())));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return account;
    }

    @GetMapping("/auth/me")
    Account me(Authentication authentication) {
        return accounts.current(authentication.getName());
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
    }
}
