package com.moa.backend.auth.application;

import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
public class MoaTokenService {
    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final long accessTokenSeconds;

    public MoaTokenService(JwtEncoder jwtEncoder, @Value("${moa.jwt.issuer}") String issuer, @Value("${moa.jwt.access-token-seconds}") long accessTokenSeconds) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.accessTokenSeconds = accessTokenSeconds;
    }

    public IssuedToken issue(Long userId) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessTokenSeconds);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(userId.toString())
                .audience(List.of("moa-api"))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }

    public static class IssuedToken {
        private final String value;
        private final Instant expiresAt;

        public IssuedToken(String value, Instant expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }

        public String getValue() {
            return value;
        }

        public Instant getExpiresAt() {
            return expiresAt;
        }
    }
}
