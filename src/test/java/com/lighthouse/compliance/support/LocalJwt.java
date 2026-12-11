package com.lighthouse.compliance.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

public final class LocalJwt {

    public static final String ISSUER = "https://issuer.example.invalid/realms/lighthouse";
    public static final String AUDIENCE = "lighthouse-api";
    private static final RSAKey KEY = generate();
    private static final RSAKey OTHER_KEY = generate();

    private LocalJwt() {
    }

    public static JwtDecoder decoder() {
        try {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(KEY.toRSAPublicKey()).build();
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(
                    JwtValidators.createDefaultWithIssuer(ISSUER),
                    new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, values -> values != null && values.contains(AUDIENCE))));
            return decoder;
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public static String token(String subject, String... roles) {
        return sign(KEY, claims(subject, AUDIENCE, Instant.now().plus(Duration.ofHours(1)), Map.of("roles", List.of(roles))));
    }

    public static String tokenWithoutRealmAccess(String subject) {
        return sign(KEY, claims(subject, AUDIENCE, Instant.now().plus(Duration.ofHours(1)), null));
    }

    public static String tokenSignedByAnotherKey(String subject, String... roles) {
        return sign(OTHER_KEY, claims(subject, AUDIENCE, Instant.now().plus(Duration.ofHours(1)), Map.of("roles", List.of(roles))));
    }

    public static String expiredToken(String subject, String... roles) {
        return sign(KEY, claims(subject, AUDIENCE, Instant.now().minus(Duration.ofHours(1)), Map.of("roles", List.of(roles))));
    }

    public static String tokenForAnotherAudience(String subject, String... roles) {
        return sign(KEY, claims(subject, "another-api", Instant.now().plus(Duration.ofHours(1)), Map.of("roles", List.of(roles))));
    }

    private static JWTClaimsSet claims(String subject, String audience, Instant expiresAt, Map<String, Object> realmAccess) {
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(subject)
                .audience(audience)
                .claim("preferred_username", subject + ".user")
                .issueTime(Date.from(expiresAt.minus(Duration.ofHours(2))))
                .expirationTime(Date.from(expiresAt));
        if (realmAccess != null) {
            builder.claim("realm_access", realmAccess);
        }
        return builder.build();
    }

    private static String sign(RSAKey key, JWTClaimsSet claims) {
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static RSAKey generate() {
        try {
            return new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
