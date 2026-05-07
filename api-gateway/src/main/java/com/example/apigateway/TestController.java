package com.example.apigateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class TestController {

    private static final Logger log = LoggerFactory.getLogger(TestController.class);

    @GetMapping("/gateway/verify-token")
    public Map<String, Object> verifyToken(@AuthenticationPrincipal Jwt jwt) {
        log.info("Received request to verify token.");
        
        if (jwt == null) {
            log.warn("JWT is null. This shouldn't happen if Spring Security is configured correctly to require authentication.");
            return Map.of("status", "error", "message", "No JWT found");
        }

        log.info("Token validation successful. Subject: {}, Issuer: {}", jwt.getSubject(), jwt.getIssuer());
        log.debug("Full token claims: {}", jwt.getClaims());

        return Map.of(
                "status", "success",
                "message", "Token is valid!",
                "subject", jwt.getSubject(),
                "issuer", jwt.getIssuer().toString(),
                "claims", jwt.getClaims()
        );
    }
}
