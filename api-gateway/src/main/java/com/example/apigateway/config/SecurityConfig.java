package com.example.apigateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        http
            .authorizeExchange(exchanges -> exchanges
                // Allow unauthenticated access to Eureka (if needed) and any specific public routes
                .pathMatchers("/eureka/**").permitAll()
                // The signup endpoint in fin-api might need to be public depending on your flow
                .pathMatchers("/api/v1/auth/signup").permitAll()
                .pathMatchers("/api/v1/auth/check").permitAll()
                // Require authentication for all other routes
                .anyExchange().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> {}) // Spring Security will automatically use the issuer-uri from application.yml
            )
            .csrf(csrf -> csrf.disable()); 
        
        return http.build();
    }
}
