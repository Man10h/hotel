package com.Man10h.authservice.service.impl;


import com.Man10h.authservice.exceptions.AuthenticationFailedException;
import com.Man10h.authservice.exceptions.GlobalException;
import com.Man10h.authservice.model.response.ClaimsResponse;
import com.Man10h.authservice.model.response.UserResponse;
import com.Man10h.authservice.service.TokenService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final SecretKey secretKey;

    @Override
    public String generateToken(UserResponse userResponse) {
        JWTClaimsSet claim = new JWTClaimsSet.Builder()
            .subject(userResponse.id())
            .expirationTime(new Date(new Date().getTime() + 60 * 60 * 1000))
            .claim("email", userResponse.email())
            .claim("roles", List.of("ROLE_" + userResponse.role()))
            .claim("scope", List.of())
            .claim("token_type", "user")
            .build();
        return signClaims(claim);
    }

    @Override
    public String generateServiceToken(String clientId, List<String> scopes, long expiresInSeconds) {
        JWTClaimsSet claim = new JWTClaimsSet.Builder()
            .subject(clientId)
            .expirationTime(new Date(new Date().getTime() + expiresInSeconds * 1000))
            .claim("roles", List.of("ROLE_SERVICE"))
            .claim("scope", scopes)
            .claim("token_type", "service")
            .build();
        return signClaims(claim);
    }

    @Override
    public Boolean validate(String token) {
        try{
            JWSVerifier verifier = new MACVerifier(secretKey);
            SignedJWT signedJWT = SignedJWT.parse(token);
            return signedJWT.verify(verifier) && new Date().before(signedJWT.getJWTClaimsSet().getExpirationTime());
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @Override
    public ClaimsResponse verify(String token) {
        try{
            if(validate(token)){
                SignedJWT signedJWT = SignedJWT.parse(token);
                String userId = signedJWT.getJWTClaimsSet().getSubject();
                List<String> roles = extractStringListClaim(signedJWT.getJWTClaimsSet().getClaim("roles"));
                List<String> scopes = extractStringListClaim(signedJWT.getJWTClaimsSet().getClaim("scope"));
                String email = (String) signedJWT.getJWTClaimsSet().getClaim("email");
                return new ClaimsResponse(userId, email, roles, scopes);
            }
            throw new AuthenticationFailedException("Invalid token");
        } catch (AuthenticationFailedException e) {
            throw e;
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    private String signClaims(JWTClaimsSet claimsSet) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS256);
        SignedJWT signedJWT = new SignedJWT(header, claimsSet);
        try{
            JWSSigner signer = new MACSigner(secretKey);
            signedJWT.sign(signer);
            return signedJWT.serialize();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    private List<String> extractStringListClaim(Object claimValue) {
        if (claimValue == null) {
            return List.of();
        }

        if (claimValue instanceof List<?> claimList) {
            return claimList.stream()
                .filter(Objects::nonNull)
                .map(Object::toString)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toList());
        }

        if (claimValue instanceof String claimString) {
            if (claimString.isBlank()) {
                return List.of();
            }

            return Arrays.stream(claimString.split("[,\\s]+"))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toList());
        }

        return List.of();
    }
}
