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
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final SecretKey secretKey;

    @Override
    public String generateToken(UserResponse userResponse) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS256);
        JWTClaimsSet claim = new JWTClaimsSet.Builder()
            .subject(userResponse.id())
            .expirationTime(new Date(new Date().getTime() + 60 * 60 * 1000))
            .claim("email", userResponse.email())
            .claim("roles", Collections.singletonList("ROLE_" + userResponse.role()))
            .build();
        SignedJWT signedJWT = new SignedJWT(header, claim);
        try{
            JWSSigner signer = new MACSigner(secretKey);
            signedJWT.sign(signer);
            return signedJWT.serialize();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }



    @Override
    public Boolean validate(String token) {
        try{
            JWSVerifier verifier = new MACVerifier(secretKey);
            SignedJWT signedJWT = SignedJWT.parse(token);
            boolean x = signedJWT.verify(verifier) && new Date().before(signedJWT.getJWTClaimsSet().getExpirationTime());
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
                List<String> roles = (List<String>) signedJWT.getJWTClaimsSet().getClaim("roles");
                String email = (String) signedJWT.getJWTClaimsSet().getClaim("email");
                return new ClaimsResponse(userId, email, roles);
            }
            throw new AuthenticationFailedException("Invalid token");

        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }
}
