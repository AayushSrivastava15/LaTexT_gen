package com.app.security;

public record AuthenticatedUser(
    String uid,
    String email,
    boolean emailVerified
) {}
