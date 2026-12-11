package com.lighthouse.compliance.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@TestConfiguration
public class LocalJwtConfig {

    @Bean
    @Primary
    JwtDecoder localJwtDecoder() {
        return LocalJwt.decoder();
    }
}
