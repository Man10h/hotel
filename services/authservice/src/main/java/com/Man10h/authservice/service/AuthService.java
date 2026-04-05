package com.Man10h.authservice.service;

import com.Man10h.authservice.model.request.UserLoginRequest;
import com.Man10h.authservice.model.request.UserRegisterRequest;
import com.Man10h.authservice.model.request.ServiceTokenRequest;
import com.Man10h.authservice.model.response.ServiceTokenResponse;

public interface AuthService {
    public String login(UserLoginRequest request);
    public void register(UserRegisterRequest request);
    ServiceTokenResponse issueServiceToken(ServiceTokenRequest request);
}
