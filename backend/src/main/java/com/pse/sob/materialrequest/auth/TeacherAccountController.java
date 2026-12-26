package com.pse.sob.materialrequest.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/account")
@PreAuthorize("hasRole('TEACHER')")
class TeacherAccountController {
    private final TeacherPasswordService passwords;

    TeacherAccountController(TeacherPasswordService passwords) { this.passwords = passwords; }

    record ChangePassword(@NotBlank String currentPassword, @NotBlank String newPassword,
                          @NotBlank String confirmPassword) {}

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@Valid @RequestBody ChangePassword input, Authentication authentication) {
        passwords.change(authentication.getName(), input.currentPassword(), input.newPassword(), input.confirmPassword());
    }
}
