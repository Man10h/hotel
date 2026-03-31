package com.Man10h.userservice.service;

import com.Man10h.userservice.model.data.User;
import com.Man10h.userservice.model.request.UpdateProfileRequest;
import com.Man10h.userservice.model.request.UserLoginRequest;
import com.Man10h.userservice.model.request.UserRegisterRequest;
import com.Man10h.userservice.model.response.UserResponse;


public interface UserService {
    public void register(UserRegisterRequest request);
    public UserResponse checkCredentials(UserLoginRequest request);
    public void updateProfile(String userId, UpdateProfileRequest request);
    public UserResponse getProfile(String userId);
}
