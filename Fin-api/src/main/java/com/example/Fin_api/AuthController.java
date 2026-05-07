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

            logger.info("User successfully created in Entra ID with ID: {}", newUserId);

            // TODO: Next step - drop a message in Azure Service Bus here!

            return ResponseEntity.ok("Registration successful. User ID: " + newUserId);
        } catch (Exception e) {
            logger.error("Failed to create user", e);
            return ResponseEntity.internalServerError().body("Registration failed.");
        }
    }

    /* Commented out custom JWT implementation
    // New Login Endpoint to Generate JWT
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody Map<String, String> payload) {
        // In a real scenario, you'd verify credentials against a DB or Azure AD here
        // For demonstration, we'll assume authentication is successful
        String email = payload.get("email");
        logger.info("Simulating login for user: {}", email);

        if (email != null && !email.isEmpty()) {
            String token = jwtService.generateToken(email);
            return ResponseEntity.ok(Map.of("token", token));
        }

        return ResponseEntity.badRequest().body("Email is required for login simulation");
    }
    */

    // New Login Endpoint using Microsoft Entra ID
    @PostMapping("/login")
    public ResponseEntity<?> loginUserWithEntraId(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        String password = payload.get("password");
        
        logger.info("Attempting Entra ID login for user: {}", email);

        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            return ResponseEntity.badRequest().body("Email and password are required for login");
        }

        try {
            // Get the token directly from Microsoft Entra ID
            String token = authService.authenticateUserWithEntraId(email, password);
            return ResponseEntity.ok(Map.of("token", token));
        } catch (Exception e) {
            logger.error("Entra ID authentication failed for user: {}", email, e);
            return ResponseEntity.status(401).body("Authentication failed: " + e.getMessage());
        }
    }

}
