# Code and SDK Integration Documentation

This document explains the Java implementation, specifically focusing on the Azure SDKs utilized within the `Fin-api` Spring Boot application.

## 1. Microsoft Graph SDK
**Purpose:** Provides a fluent Java API to interact with Microsoft Entra ID (and other Microsoft 365 services). It abstracts away the complexity of raw REST HTTP calls.

**Maven Dependency:**
```xml
<dependency>
    <groupId>com.microsoft.graph</groupId>
    <artifactId>microsoft-graph</artifactId>
    <version>6.4.0</version>
</dependency>
```

**Implementation Details:**
*   **`GraphConfig.java`**: Configures the `GraphServiceClient`. It uses `ClientSecretCredentialBuilder` (from the Azure Identity SDK) to authenticate using the Client ID, Tenant ID, and the Client Secret fetched from Key Vault.
*   **`AuthService.java`**: Uses the `GraphServiceClient` to create users.
    *   Creates a `PasswordProfile`.
    *   Maps payload data to a `com.microsoft.graph.models.User` object.
    *   Executes `graphClient.users().post(user)` to create the user in the Entra directory.

## 2. Azure Identity SDK
**Purpose:** Provides token authentication across all Azure SDKs. It simplifies authenticating whether the app is running locally (using Azure CLI credentials) or in the cloud (using Managed Identities).

**Maven Dependency:**
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-identity</artifactId>
    <version>1.11.1</version>
</dependency>
```

**Implementation Details:**
*   **`KeyVaultConfig.java`**: Uses `DefaultAzureCredentialBuilder`. This is a chained token credential that attempts multiple authentication methods (Environment variables, Managed Identity, Azure CLI, IntelliJ, etc.) in sequence. It allows seamless transition from local development to Azure deployment without code changes.
*   **`GraphConfig.java`**: Uses `ClientSecretCredential` to specifically authenticate as the registered Entra ID application.

## 3. Azure Security Key Vault Secrets SDK
**Purpose:** Allows the application to securely fetch secrets from Azure Key Vault at runtime.

**Maven Dependency:**
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-security-keyvault-secrets</artifactId>
    <version>4.8.0</version>
</dependency>
```

**Implementation Details:**
*   **`KeyVaultConfig.java`**: Configures the `SecretClient` bean, pointing it to the vault URL and using `DefaultAzureCredential` for authentication.
*   **`KeyVaultService.java`**: A service wrapper around `SecretClient`. It uses `secretClient.getSecret(secretName).getValue()` to retrieve the plaintext secret string dynamically.

## 4. Azure Messaging Service Bus SDK
**Purpose:** Enables the application to send messages to Azure Service Bus queues or topics.

**Maven Dependency:**
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-messaging-servicebus</artifactId>
    <version>7.17.17</version>
</dependency>
```

**Implementation Details:**
*   **`ServiceBusConfig.java`**: Configures a `ServiceBusSenderClient` bean. It retrieves the connection string via `KeyVaultService` and builds the client pointing to the specific `registration-notifications` queue.
*   **`AuthService.java`**: After successful user creation, it constructs a JSON string, wraps it in a `ServiceBusMessage`, and calls `serviceBusSenderClient.sendMessage(message)` to publish it to the queue.

## 5. SLF4J and Logback (Logging)
**Purpose:** Standard structured logging for debugging and tracking application flow.

**Maven Dependency:**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-logging</artifactId>
</dependency>
```

**Implementation Details:**
*   Used throughout `AuthController`, `AuthService`, and `KeyVaultService` to log `INFO` for major lifecycle events (e.g., successful user creation) and `DEBUG` for variable state (e.g., generated UPNs, payload formatting). Replaced legacy `System.out.println` statements.
