package com.Man10h.userservice.controller;

import com.Man10h.userservice.model.request.UpdateProfileRequest;
import com.Man10h.userservice.model.request.UserLoginRequest;
import com.Man10h.userservice.model.request.UserRegisterRequest;
import com.Man10h.userservice.model.response.UserResponse;
import com.Man10h.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> profile(@AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(
            userService.getProfile(userId)
        );
    }

    @PostMapping("/profile")
    public ResponseEntity<?> updateProfile(@AuthenticationPrincipal String userId,
                                           @RequestBody UpdateProfileRequest request) {
        userService.updateProfile(userId, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/register")
    public ResponseEntity<?> register( @RequestBody UserRegisterRequest request) {
        userService.register(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/check")
    public ResponseEntity<UserResponse> checkCredentials(@RequestBody UserLoginRequest request) {
        return ResponseEntity.ok(userService.checkCredentials(request));
    }
}
