package com.pse.sob.materialrequest.auth;

public record Account(long id, String fullName, String email, String role, boolean mustChangePassword) {
}
