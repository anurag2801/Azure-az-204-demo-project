# API Gateway Service

This is the API Gateway service for the Azure microservices project. It is built using **Spring Boot 3.2.4**, **Spring Cloud Gateway MVC**, and **Spring Security (OAuth2 Resource Server)**. It serves as the single entry point for external clients to interact with backend microservices and runs on a traditional servlet container (Tomcat).

## Architecture & Flow

This gateway manages routing and acts as the centralized point for security and authentication.

1.  **Token Generation (Identity Service)**:
    Client authentication is handled by a separate Identity Microservice using Azure Identity and Microsoft Authentication Library (MSAL). Upon successful login, the client receives a JSON Web Token (JWT).
    *   **Note:** The system is currently configured to pass and validate **ID Tokens** (v2.0) instead of Graph API Access tokens, as Graph tokens use proprietary signing that cannot be validated by standard JWT libraries.

2.  **Token Verification (API Gateway)**:
    When a client makes a request to a backend service, they must pass the JWT in the `Authorization` header as a Bearer token. This API Gateway intercepts the request and verifies the token's validity, signature, and expiration against the explicitly configured Azure Entra ID JWKS (JSON Web Key Set) endpoint.

3.  **Routing**:
    Once the token is verified, the API Gateway routes the request to the appropriate downstream microservice using Spring Cloud Gateway MVC's routing rules. Currently, service discovery is disabled, and routes are hardcoded.

## Gateway Implementation: Servlet (Tomcat) vs. Reactive (Netty)

This project has been configured to use **Spring Cloud Gateway MVC**, which is built on the traditional Spring MVC and servlet stack (using Tomcat as the embedded server).

This is a change from the default **Spring Cloud Gateway**, which is built on Spring WebFlux and runs on a reactive, non-blocking server (Netty). The switch was made to use a familiar servlet-based environment.

## Configuration Details

### 1. Maven Dependencies (`pom.xml`)
To enable the servlet-based gateway, the following dependencies are used:
*   `spring-cloud-starter-gateway-mvc`: Provides the core gateway functionality on the servlet stack.
*   `spring-boot-starter-web`: Provides the Spring MVC framework and an embedded Tomcat server.
*   `nimbus-jose-jwt`: Explicitly added to ensure proper JWT signature validation and parsing capabilities.

### 2. Security Configuration (`SecurityConfig.java`)
The gateway utilizes standard Spring Security for servlets (`@EnableWebSecurity`).
*   **Public Endpoints**: Unauthenticated access is allowed for specific authentication-related endpoints (`/api/v1/auth/signup`, `/api/v1/auth/check`).
*   **Protected Endpoints**: All other endpoints require the user to be authenticated.
*   **Custom JWT Decoder**: A custom `NimbusJwtDecoder` bean is configured to strictly fetch public keys from the designated tenant's v2.0 `jwk-set-uri`. Strict issuer validation is temporarily bypassed to ensure successful signature validation across varying Azure AD token formats (v1 vs v2).

### 3. Application Properties (`application.yml`)
The main configuration file handles routing and security properties.
*   **JWK Set URI**: `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` is configured with the explicit URL to fetch the Azure AD tenant's public keys. This is prioritized over `issuer-uri` to avoid Microsoft Entra ID issuer mismatch issues.
*   **Routing Rules (`spring.cloud.gateway.mvc.routes`)**:
    *   Routes are defined under the `mvc` key.
    *   Service URIs are currently hardcoded (e.g., `http://localhost:8082`) as service discovery is not in use.

## Testing Token Verification

A dedicated endpoint has been provided within the API Gateway to verify that the token validation process is configured and working correctly.

### Endpoint: `/gateway/verify-token`

This endpoint requires authentication. If Spring Security successfully validates the provided JWT against the Azure Entra ID JWKS endpoint, the request is allowed through, and the endpoint returns the parsed token details.

**How to test using cURL:**
Note: The server port is `8081`.

```sh
curl -X GET http://localhost:8081/gateway/verify-token \
  -H "Authorization: Bearer <YOUR_ACTUAL_JWT_TOKEN_HERE>"
```

**Expected Responses:**

*   **Success (200 OK):** If the token is valid, you will receive a JSON response showing the token's subject, issuer, and a full map of its claims.
*   **Unauthorized (401):** If the token is missing, expired, or invalid, Spring Security will reject the request.

---

## Troubleshooting Azure AD JWT Validation (`401 Unauthorized`)

If the `/gateway/verify-token` endpoint returns `401 Unauthorized` with the console error `Signed JWT rejected: Another algorithm expected, or no matching key(s) found`, check the following common pitfalls:

### 1. Cross-Tenant Token Generation
**Symptom:** The API Gateway is configured with Tenant A's keys, but the client generated a token from Tenant B.
**Fix:** Decode the token at `jwt.ms` and check the `iss` (issuer) and `tid` (tenant ID) claims. Ensure the tenant ID in the token exactly matches the tenant ID configured in the Gateway's `jwk-set-uri`. Both the Identity Service and the Gateway must operate on the same tenant.

### 2. Using Microsoft Graph Access Tokens
**Symptom:** The token's `aud` (audience) claim is `https://graph.microsoft.com` or `00000003-0000-0000-c000-000000000000`.
**Fix:** Graph API access tokens use proprietary signing and cannot be validated by standard JWT libraries. Either:
*   Pass the **ID Token** instead of the Access Token.
*   Configure the Identity Service to request a token scoped for a custom API (e.g., `api://<client-id>/access_as_user`) rather than `User.Read`.

### 3. v1.0 vs v2.0 Issuer Mismatch
**Symptom:** The token is a v1.0 token (`iss` contains `sts.windows.net`), but the gateway expects a v2.0 issuer (`iss` contains `login.microsoftonline.com/.../v2.0`), or vice versa.
**Fix:** This project utilizes an explicit `jwk-set-uri` and a custom `NimbusJwtDecoder` to bypass strict issuer string matching, focusing purely on cryptographic signature verification to avoid this common Entra ID quirk.
