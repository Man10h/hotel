package com.Man10h.authservice.controller;


import com.Man10h.authservice.model.request.ServiceTokenRequest;
import com.Man10h.authservice.model.request.UserLoginRequest;
import com.Man10h.authservice.model.request.UserRegisterRequest;
import com.Man10h.authservice.model.response.ClaimsResponse;
import com.Man10h.authservice.model.response.ServiceTokenResponse;
import com.Man10h.authservice.service.AuthService;
import com.Man10h.authservice.service.TokenService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final TokenService tokenService;

    @PostMapping("/verify")
    public ResponseEntity<ClaimsResponse> verifyToken(@RequestHeader("Authorization") String bearer) {
        String token = bearer.substring(7);
        return ResponseEntity.ok(tokenService.verify(token));
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody UserLoginRequest userLoginRequest) {
        return ResponseEntity.ok(authService.login(userLoginRequest));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody UserRegisterRequest userRegisterRequest) {
        authService.register(userRegisterRequest);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/service-token")
    public ResponseEntity<ServiceTokenResponse> issueServiceToken(@RequestBody ServiceTokenRequest request) {
        return ResponseEntity.ok(authService.issueServiceToken(request));
    }


}
