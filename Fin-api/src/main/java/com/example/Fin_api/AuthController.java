package com.example.Fin_api;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    // ANSI color codes for logging
    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_GREEN = "\u001B[32m";
    private static final String ANSI_RED = "\u001B[31m";

    @Autowired
    AuthService authService;

    // Commented out as per request
    // @Autowired
    // JwtService jwtService;

    @GetMapping("check")
    public String getStatus (){
        logger.info("Health check endpoint hit");
        return "Api app working";
    }

    @PostMapping("/signup")
    public ResponseEntity<String> registerUser(@RequestBody Map<String, String> payload) {
        try {
            logger.info("Received registration request for user: {}", payload.get("email"));
            
            // Call the Graph API via our Service
            String newUserId = authService.createUserInEntraId(payload);

            logger.info(ANSI_GREEN + "User successfully created in Entra ID with ID: {}" + ANSI_RESET, newUserId);

            return ResponseEntity.ok("Registration successful. User ID: " + newUserId);
        } catch (Exception e) {
            logger.error(ANSI_RED + "Failed to create user" + ANSI_RESET, e);
            return ResponseEntity.internalServerError().body("Registration failed.");
        }
    }

    // New Login Endpoint using Microsoft Entra ID
    @PostMapping("/login")
    public ResponseEntity<?> loginUserWithEntraId(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        String password = payload.get("password");
        
        logger.info("Received login request for user: {}", email);

        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            logger.warn("Login attempt failed: Email or password missing in request payload");
            return ResponseEntity.badRequest().body("Email and password are required for login");
        }

        try {
            logger.debug("Delegating authentication to AuthService for user: {}", email);
            // Get the token directly from Microsoft Entra ID
            String token = authService.authenticateUserWithEntraId(email, password);
            
            logger.info(ANSI_GREEN + "Authentication successful. Token generated for user: {}" + ANSI_RESET, email);
            return ResponseEntity.ok(Map.of("token", token));
        } catch (Exception e) {
            logger.error(ANSI_RED + "Entra ID authentication failed for user: {}. Reason: {}" + ANSI_RESET, email, e.getMessage(), e);
            return ResponseEntity.status(401).body("Authentication failed: " + e.getMessage());
        }
    }

}
