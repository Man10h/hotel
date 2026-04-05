package com.Man10h.gateway.model;

import java.util.List;

public record ClaimsResponse(
    String userId,
    String email,
    List<String> roles,
    List<String> scopes
) {
}
