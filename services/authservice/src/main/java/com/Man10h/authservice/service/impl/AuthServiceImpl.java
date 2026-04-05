package com.Man10h.authservice.service.impl;

import com.Man10h.authservice.exceptions.AuthenticationFailedException;
import com.Man10h.authservice.exceptions.GlobalException;
import com.Man10h.authservice.model.request.ServiceTokenRequest;
import com.Man10h.authservice.model.request.UserLoginRequest;
import com.Man10h.authservice.model.request.UserRegisterRequest;
import com.Man10h.authservice.model.response.ServiceTokenResponse;
import com.Man10h.authservice.model.response.UserResponse;
import com.Man10h.authservice.service.AuthService;
import com.Man10h.authservice.service.TokenService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    @Value("${userservice.url}")
    private String userServiceUrl;
    @Value("${auth.service-token.client-id}")
    private String serviceClientId;
    @Value("${auth.service-token.client-secret}")
    private String serviceClientSecret;
    @Value("${auth.service-token.scope}")
    private String serviceScopes;
    @Value("${auth.service-token.expires-in-seconds}")
    private long serviceTokenExpiresInSeconds;

    private final TokenService tokenService;
    private final RestTemplate restTemplate;


    @Override
    @CircuitBreaker(name = "userservice", fallbackMethod = "loginFallback")
    @Retry(name = "userservice", fallbackMethod = "loginFallback")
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
                if(userResponse == null){
                    throw new IllegalArgumentException("Failed to login");
                }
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
    @CircuitBreaker(name = "userservice", fallbackMethod = "registerFallback")
    @Retry(name = "userservice", fallbackMethod = "registerFallback")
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

    private String loginFallback(UserLoginRequest request, Throwable throwable) {
        throw new GlobalException("User service is unavailable");
    }

    private void registerFallback(UserRegisterRequest request, Throwable throwable) {
        throw new GlobalException("User service is unavailable");
    }

    @Override
    public ServiceTokenResponse issueServiceToken(ServiceTokenRequest request) {
        if (request == null) {
            throw new AuthenticationFailedException("Invalid service credentials");
        }

        if (!serviceClientId.equals(request.clientId()) || !serviceClientSecret.equals(request.clientSecret())) {
            throw new AuthenticationFailedException("Invalid service credentials");
        }

        List<String> allowedScopes = parseScopes(serviceScopes);
        if (allowedScopes.isEmpty()) {
            throw new GlobalException("Service scope configuration is empty");
        }

        List<String> requestedScopes = parseScopes(request.scope());
        if (requestedScopes.isEmpty()) {
            requestedScopes = allowedScopes;
        }

        boolean hasInvalidScope = requestedScopes.stream().anyMatch(scope -> !allowedScopes.contains(scope));
        if (hasInvalidScope) {
            throw new AuthenticationFailedException("Invalid service scope request");
        }

        String accessToken = tokenService.generateServiceToken(request.clientId(), requestedScopes, serviceTokenExpiresInSeconds);
        return new ServiceTokenResponse(accessToken, "Bearer", serviceTokenExpiresInSeconds, String.join(" ", requestedScopes));
    }

    private List<String> parseScopes(String scopesRaw) {
        if (scopesRaw == null || scopesRaw.isBlank()) {
            return List.of();
        }

        return Arrays.stream(scopesRaw.trim().split("[,\\s]+"))
            .map(String::trim)
            .filter(scope -> !scope.isBlank())
            .distinct()
            .collect(Collectors.toList());
    }

}
