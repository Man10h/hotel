package com.Man10h.authservice.model.response;

import java.util.List;

public record ClaimsResponse(
    String userId,
    String email,
    List<String> roles,
    List<String> scopes
) {
}
