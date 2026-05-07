# Codebase, SDKs, and Integration Guide

This document details the Java/Spring Boot implementation of the `Fin-api`, specifically focusing on the Azure SDKs utilized, their purpose, and how they integrate into the application architecture.

## 1. Identity & Authentication (`azure-identity`)
**Maven Dependency:** `com.azure:azure-identity`

### Purpose:
The Azure Identity library provides token authentication support across the Azure SDK for Java. It implements a variety of credential types that abstract away the complexity of fetching OAuth 2.0 tokens from Entra ID.

### Key Implementation: `DefaultAzureCredential`
Located in: `KeyVaultConfig.java`
```java
return new SecretClientBuilder()
    .vaultUrl(keyVaultUrl)
    .credential(new DefaultAzureCredentialBuilder().build())
    .buildClient();
```
**Why this matters (AZ-204 Focus):** `DefaultAzureCredential` is the recommended way to authenticate in Azure. It chains multiple authentication mechanisms together. When running locally, it seamlessly uses your Azure CLI (`az login`) credentials. When deployed to Azure (App Service, Container Apps, AKS), it automatically detects and uses the resource's System-Assigned or User-Assigned **Managed Identity**. This requires zero code changes between environments.

---

## 2. Secrets Management (`azure-security-keyvault-secrets`)
**Maven Dependency:** `com.azure:azure-security-keyvault-secrets`

### Purpose:
Provides the `SecretClient` used to programmatically retrieve secret values from Azure Key Vault.

### Key Implementation: `KeyVaultService.java`
```java
public String getSecret(String secretName) {
    KeyVaultSecret secret = secretClient.getSecret(secretName);
    return secret.getValue();
}
```
**Architecture Flow:** 
1. `application.yaml` provides only the Key Vault URL.
2. At startup, Spring configuration classes (`GraphConfig`, `ServiceBusConfig`) call `KeyVaultService` to fetch their respective credentials dynamically.
3. This ensures secrets are never exposed in source control or environment variables.

---

## 3. Microsoft Graph API (`microsoft-graph`)
**Maven Dependency:** `com.microsoft.graph:microsoft-graph`

### Purpose:
Provides a fluent Java wrapper to interact with the Microsoft Graph REST API, which is the gateway to data and intelligence in Microsoft 365 and Entra ID.

### Key Implementation: User Creation (`AuthService.java`)
```java
// 1. Authenticate GraphClient (in GraphConfig.java) using ClientSecretCredential
ClientSecretCredential credential = new ClientSecretCredentialBuilder()
        .clientId(clientId).tenantId(tenantId).clientSecret(clientSecret).build();

// 2. Build User Object
User user = new User();
user.setDisplayName(name);
user.setUserPrincipalName(userPrincipalName);
user.setPasswordProfile(passwordProfile);

// 3. Post to Graph API
User createdUser = graphClient.users().post(user);
```
**Important Note:** Because this runs as a backend service (Daemon App), we use the `ClientSecretCredential` (Client Credentials Grant Flow). The application acts as itself, not on behalf of a user, which is why we had to grant "Application Permissions" (and Admin Consent) in the Entra ID configuration.

---

## 4. Entra ID Authentication / Token Generation (`msal4j`)
**Maven Dependency:** `com.microsoft.azure:msal4j`

### Purpose:
The Microsoft Authentication Library (MSAL) for Java enables the application to authenticate users and acquire security tokens from Microsoft Entra ID.

### Key Implementation: User Login & Token Generation (`AuthService.java`)
```java
PublicClientApplication pca = PublicClientApplication.builder(clientId)
        .authority(authority)
        .build();

UserNamePasswordParameters parameters = UserNamePasswordParameters.builder(
        scopes, email, password.toCharArray()).build();

IAuthenticationResult result = pca.acquireToken(parameters).join();
return result.accessToken();
```
**Architecture Flow (ROPC vs. Standard OAuth 2.0):**
*   **Current Implementation (ROPC):** The application uses the **Resource Owner Password Credentials (ROPC)** flow. This allows the backend to take the user's username and password directly via a custom React POST request and exchange it for a JWT from Entra ID. This keeps the user within the custom branded UI. However, ROPC does *not* support Multi-Factor Authentication (MFA) or self-service password resets.
*   **Alternative (Standard OAuth 2.0 Authorization Code):** If MFA, conditional access, or password resets are required, the architecture must switch to the standard v2.0 endpoint. In that flow, the backend `/login` endpoint is removed. Instead, the React frontend redirects the user's browser directly to `login.microsoftonline.com`, where Microsoft handles the secure credential collection and MFA before redirecting back to the app.

### API Testing Flow (Postman / cURL)
The complete authentication lifecycle can be tested locally using the following sequence:

**1. Create the User (Signup)**
```sh
curl --location 'http://localhost:8080/api/v1/auth/signup' \
--header 'Content-Type: application/json' \
--data-raw '{
    "name": "Test User",
    "email": "testuser@yourdomain.onmicrosoft.com",
    "phone": "+1234567890",
    "password": "SuperSecretPassword123!"
}'
```

**2. Generate Token (Login)**
```sh
curl --location 'http://localhost:8080/api/v1/auth/login' \
--header 'Content-Type: application/json' \
--data-raw '{
    "email": "testuser@yourdomain.onmicrosoft.com",
    "password": "SuperSecretPassword123!"
}'
```

---

## 5. Azure Service Bus (`azure-messaging-servicebus`)
**Maven Dependency:** `com.azure:azure-messaging-servicebus`

### Purpose:
Provides the `ServiceBusSenderClient` to enqueue messages into Azure Service Bus queues or topics.

### Key Implementation: Message Publishing (`AuthService.java`)
```java
// 1. Format Payload
String messagePayload = String.format("{\"userId\": \"%s\", \"email\": \"%s\"... }", ...);

// 2. Create Message
ServiceBusMessage message = new ServiceBusMessage(messagePayload);

// 3. Send to Queue
serviceBusSenderClient.sendMessage(message);
```
**Architecture Flow:** 
Instead of blocking the HTTP thread while attempting to send an email via a third-party service, the application drops a lightweight JSON payload onto the Service Bus queue. The API immediately returns a `200 OK` to the React frontend. An external Azure Function (Event-Driven Architecture) will pick up this message asynchronously to perform the heavy lifting of notification delivery.
