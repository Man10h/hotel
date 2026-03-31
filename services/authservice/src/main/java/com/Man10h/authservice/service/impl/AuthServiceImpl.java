package com.Man10h.authservice.service.impl;



import com.Man10h.authservice.exceptions.AuthenticationFailedException;
import com.Man10h.authservice.exceptions.GlobalException;
import com.Man10h.authservice.model.request.UserLoginRequest;

import com.Man10h.authservice.model.request.UserRegisterRequest;
import com.Man10h.authservice.model.response.UserResponse;
import com.Man10h.authservice.service.AuthService;
import com.Man10h.authservice.service.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;




@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    @Value("${userservice.url}")
    private String userServiceUrl;

    private final TokenService tokenService;
    private final RestTemplate restTemplate;


    @Override
    public String login(UserLoginRequest request) {
        try{
            String url = userServiceUrl + "/check";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<UserLoginRequest> requestEntity = new HttpEntity<>(request, headers);

            ResponseEntity<UserResponse> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                UserResponse.class
            );
            if(response.getStatusCode().is2xxSuccessful()) {
                UserResponse userResponse = response.getBody();
                return tokenService.generateToken(userResponse);
            }
            else {
                throw new AuthenticationFailedException("Failed to login");
            }
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @Override
    public void register(UserRegisterRequest request) {
        String url = userServiceUrl + "/register";

        HttpEntity<UserRegisterRequest> requestEntity = new HttpEntity<>(request);

        ResponseEntity<?> response = restTemplate.exchange(
            url,
            HttpMethod.POST,
            requestEntity,
            Void.class
        );

        if(!response.getStatusCode().is2xxSuccessful()) {
            throw new GlobalException("Failed to call user service");
        }
    }


}
