package com.Man10h.authservice.service;


import com.Man10h.authservice.model.response.ClaimsResponse;
import com.Man10h.authservice.model.response.UserResponse;

public interface TokenService {
    public String generateToken(UserResponse userResponse);
    public Boolean validate(String token);
    public ClaimsResponse verify(String token);
}
