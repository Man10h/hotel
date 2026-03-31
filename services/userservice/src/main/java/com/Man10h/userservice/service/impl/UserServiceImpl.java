package com.Man10h.userservice.service.impl;

import com.Man10h.userservice.exceptions.AccountNotEnabledException;
import com.Man10h.userservice.exceptions.AuthenticationFailedException;
import com.Man10h.userservice.exceptions.UserAlreadyExistsException;
import com.Man10h.userservice.exceptions.UserNotFoundException;
import com.Man10h.userservice.model.data.Role;
import com.Man10h.userservice.model.data.User;
import com.Man10h.userservice.model.data.UserRepository;
import com.Man10h.userservice.model.request.UpdateProfileRequest;
import com.Man10h.userservice.model.request.UserLoginRequest;
import com.Man10h.userservice.model.request.UserRegisterRequest;
import com.Man10h.userservice.model.response.UserResponse;
import com.Man10h.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;


@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    @Override
    public void register(UserRegisterRequest request) {
        Optional<User> optionalUser = userRepository.findByEmail(request.email());
        if(optionalUser.isPresent()){
            throw new UserAlreadyExistsException("Email already in use");
        }

        User user = User.builder()
            .email(request.email())
            .password(passwordEncoder.encode(request.password()))
            .phone(request.phone())
            .fullName(request.fullName())
            .gender(request.gender())
            .enabled(true)
            .role(Role.USER)
            .createdAt(LocalDateTime.now())
            .build();
        userRepository.save(user);
    }

    @Override
    public UserResponse checkCredentials(UserLoginRequest request) {
        Optional<User> optionalUser = userRepository.findByEmail(request.email());
        if (optionalUser.isEmpty()) {
            throw new UserNotFoundException("User not found");
        }
        User user = optionalUser.get();
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new AuthenticationFailedException("Password is incorrect");
        }
        if(!user.getEnabled()){
            throw new AccountNotEnabledException("User is not enabled");
        }
        return new UserResponse(
            user.getId(),
            user.getEmail(),
            null,
            user.getPhone(),
            user.getFullName(),
            true,
            user.getRole().name()
        );
    }

    @Transactional
    public void updateProfile(String userId, UpdateProfileRequest request) {
        Optional<User> optionalUser = userRepository.findById(userId);
        if (optionalUser.isEmpty()) {
            throw new UserNotFoundException("User not found");
        }
        User user = optionalUser.get();
        if(request.fullName() != null && !request.fullName().isEmpty()){
            user.setFullName(request.fullName());
        }
        if(request.gender() != null && !request.gender().isEmpty()){
            user.setGender(request.gender());
        }
        if(request.phone() != null && !request.phone().isEmpty()){
            user.setPhone(request.phone());
        }
        userRepository.save(user);
    }

    @Override
    public UserResponse getProfile(String userId) {
        return userRepository.findById(userId)
            .map(user -> {
                return new UserResponse(
                    user.getId(),
                    user.getEmail(),
                    null,
                    user.getPhone(),
                    user.getFullName(),
                    user.getEnabled(),
                    user.getRole().name()
                );
            }).orElseThrow(() -> new UserNotFoundException("User not found"));
    }


}
