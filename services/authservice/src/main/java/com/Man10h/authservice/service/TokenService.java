package com.Man10h.authservice.service;


import com.Man10h.authservice.model.response.ClaimsResponse;
import com.Man10h.authservice.model.response.UserResponse;

import java.util.List;

public interface TokenService {
    public String generateToken(UserResponse userResponse);
    String generateServiceToken(String clientId, List<String> scopes, long expiresInSeconds);
    public Boolean validate(String token);
    public ClaimsResponse verify(String token);
}
