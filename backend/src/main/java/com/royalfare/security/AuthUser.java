package com.royalfare.security;

import java.util.List;

/** The authenticated account attached to a request (customer or staff). */
public record AuthUser(String id, String email, String firstName, String lastName, String phone,
                       String role, List<String> permissions, String status, Boolean isVerified) {}
