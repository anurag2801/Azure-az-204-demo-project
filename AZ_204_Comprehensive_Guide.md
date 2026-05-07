# Comprehensive Azure Microservices Architecture Guide (AZ-204 Focus)

This document serves as the master guide for the Azure Microservices project. It outlines the architecture, the specific Azure SDKs implemented, full Azure Portal configuration steps, alternative approaches, and specific AZ-204 exam focus areas related to this project.

---

## 1. Project Architecture & Microservices

The application is a financial portal consisting of the following components:

1.  **Frontend (`react-app`)**: A React SPA.
    *   **Deployment Target:** Azure App Service or Azure Static Web Apps.
2.  **API Gateway (`api-gateway`)**: Spring Cloud Gateway.
    *   **Deployment Target:** Azure Spring Apps (using the managed Spring Cloud Gateway component).
3.  **Identity & Messaging API (`Fin-api`)**: Spring Boot service.
    *   **Deployment Target:** Azure Spring Apps.
4.  **Storage & Database Service (`storage-service`)**: Spring Boot service.
    *   **Deployment Target:** Azure Spring Apps.
5.  **Serverless Processing (`fin-function`)**: Azure Functions (Java). Listens to Azure Service Bus and sends welcome emails.
    *   **Deployment Target:** Azure Functions App.
6.  **Container Registry (`ACR`)**: Azure Container Registry.
    *   **Purpose:** Stores the container image for the `Fin-api`.

---

## 2. Azure SDKs & Dependencies Used (Per Service)

### 2.1 `Fin-api` (Identity & Messaging)
*   **SDK:** `com.microsoft.azure:msal4j` (Microsoft Authentication Library for Java)
    *   **Why:** Used to authenticate users against Microsoft Entra ID. We use a Resource Owner Password Credentials (ROPC) flow here to exchange credentials directly for a token.
    *   **Alternatives:** A frontend `MSAL.js` implementation (Implicit or Auth Code Flow) is generally preferred for SPAs, but `msal4j` is the standard for backend service-to-service or legacy backend auth scenarios.
*   **SDK:** `com.microsoft.graph:microsoft-graph`
    *   **Why:** Used to create User objects programmatically in Entra ID.
    *   **Alternatives:** Direct REST API calls to the Graph endpoints. The SDK is preferred for type safety and handling auth/retries.
*   **SDK:** `com.azure:azure-messaging-servicebus`
    *   **Why:** Used to drop a `UserRegistered` message onto a Service Bus queue. This decouples the API from the email-sending process.
    *   **Alternatives:** Azure Storage Queues (simpler, cheaper, but less robust), Azure Event Grid (better for state changes), Azure Event Hubs (for massive data streams).
*   **SDK:** `com.azure:azure-identity` & `com.azure:azure-security-keyvault-secrets`
    *   **Why:** `azure-identity` provides `DefaultAzureCredential` to authenticate via Managed Identities. `keyvault-secrets` is used to fetch secrets dynamically at runtime.
    *   **Alternatives:** Azure App Configuration (better for non-secret toggles), hardcoding in Application Settings (not recommended for secrets).

### 2.2 `storage-service` (Data & Persistence)
*   **SDK:** `com.azure.spring:spring-cloud-azure-starter-storage-blob`
    *   **Why:** Spring integration for Blob Storage. Allows using the `azure-blob://` protocol via standard Spring `ResourceLoader`.
    *   **Alternatives:** The raw `com.azure:azure-storage-blob` SDK provides more control over block/page blobs but is more verbose.
*   **SDK:** `com.microsoft.sqlserver:mssql-jdbc`
    *   **Why:** The official JDBC driver needed to connect Spring Data JPA to an Azure SQL Database.

### 2.3 `api-gateway` (Routing & Security)
*   **SDK:** `org.springframework.boot:spring-boot-starter-oauth2-resource-server`
    *   **Why:** Turns the gateway into an OAuth2 Resource Server. It validates the JWT signature against the Entra ID public keys via the `jwk-set-uri`.

### 2.4 `fin-function` (Serverless & Communication)
*   **SDK:** `com.microsoft.azure.functions:azure-functions-java-library`
    *   **Why:** The core SDK providing annotations like `@FunctionName` and `@ServiceBusQueueTrigger` to define the serverless entry points.
*   **SDK:** `com.azure:azure-communication-email`
    *   **Why:** Used to send emails via Azure Communication Services (ACS). This is the modern, Azure-native alternative to third-party services like SendGrid.
    *   **Alternatives:** SendGrid (still widely supported in Azure via marketplace integrations).

---

## 3. Full Azure Portal Configuration Guide

### 3.1 Azure Container Registry (ACR)
1.  **Creation:** Search "Container registries" -> **+ Create**. Choose the `Basic` SKU for this project.
2.  **Configuration:** Under **Settings** -> **Access keys**, enable the **Admin user** to allow the Jib Maven plugin to push images. (For AZ-204, know that Service Principals with the `AcrPush` role are best practice for CI/CD).

### 3.2 Azure Spring Apps
1.  **Creation:** Search "Azure Spring Apps" -> **+ Create**. Choose the `Standard` tier.
2.  **Managed Identity:** After creating the apps (`Fin-api`, `storage-service`), go to each app's **Identity** setting and enable the **System-assigned** Managed Identity. You must grant this identity access to Key Vault and Blob Storage.

### 3.3 Azure Blob Storage
1.  **Creation:** Search "Storage accounts" -> **+ Create**. Choose `Standard` performance and `LRS` redundancy.
2.  **Containers:** Create a container named `fin-documents` (Private access).
3.  **Security:** Go to **Access control (IAM)** and assign the `Storage Blob Data Contributor` role to the Spring App's Managed Identity. (The legacy method is copying the Connection String from the **Access keys** blade).

### 3.4 Azure SQL Database
1.  **Creation:** Search "SQL databases" -> **+ Create**. Create a new server. Choose the **Basic** compute tier.
2.  **Networking:** In the SQL Server firewall settings, check **Allow Azure services and resources to access this server** (crucial for Spring Apps to connect) and add your local IP.

### 3.5 Azure Key Vault
1.  **Creation:** Search "Key vaults" -> **+ Create**. Choose the `Standard` tier.
2.  **Access:** Set the permission model to **Azure role-based access control (RBAC)**.
3.  **IAM:** Grant the `Key Vault Secrets User` role to the Spring App's Managed Identity, and `Key Vault Secrets Officer` to your own account so you can add secrets.

### 3.6 Azure Service Bus
1.  **Creation:** Search "Service Bus" -> **+ Create**. Select the `Standard` pricing tier (required if you want to use Topics/Subscriptions later).
2.  **Queues:** Create a queue named `registration-notifications`.
3.  **Access:** The `fin-function` needs the connection string (found under **Shared access policies**). For the `Fin-api`, use Managed Identity by assigning the `Azure Service Bus Data Sender` role.

### 3.7 Azure Communication Services (ACS)
1.  **Creation:** Search "Communication Services" -> **+ Create**.
2.  **Email Domain:** You must provision an Email Communication Service domain (either an Azure managed domain for testing or a custom domain). Link this domain to your ACS resource.
3.  **Access:** Copy the Connection String and provide it to the `fin-function` environment variables (`ACS_CONNECTION_STRING`), along with the provisioned `ACS_SENDER_EMAIL`.

### 3.8 Azure Functions
1.  **Creation:** Search "Function App" -> **+ Create**. Choose `Consumption` plan, Java runtime, and Linux OS.
2.  **Configuration:** Under **Environment variables** (or Configuration), add the `ServiceBusConnection`, `ACS_CONNECTION_STRING`, and `ACS_SENDER_EMAIL` settings.

---

## 4. AZ-204 Exam Focus Questions

*   **Compute:** You are migrating `storage-service`. Which service provides the most Spring-native features (like managed Eureka/Config servers)?
    *   *Answer:* Azure Spring Apps. Azure Container Apps is good for general containers, but Spring Apps is optimized specifically for Spring Boot.
*   **Storage Access:** How can the React app securely upload a file directly to Blob Storage without sending the data through the `storage-service` backend?
    *   *Answer:* The backend should generate a **Shared Access Signature (SAS)** URI with write permissions and a short expiry time, returning it to the frontend to perform the direct upload.
*   **Key Vault Integration:** Your `Fin-api` reads secrets from Key Vault on startup. If a secret rotates in Key Vault, how does the app get the new value?
    *   *Answer:* By default, it requires an app restart. To handle dynamic rotation without restarts, you would need to integrate **Azure App Configuration** alongside Key Vault to push refresh events.
*   **Messaging:** Why use Service Bus instead of Storage Queues for the `registration-notifications` queue?
    *   *Answer:* Service Bus supports guaranteed ordering (Sessions), transactional processing, and robust Dead-Letter Queues (DLQ) for when email sending fails. Storage Queues are simpler and cheaper but lack these enterprise features.
*   **Functions:** Your `fin-function` is failing to send emails randomly due to ACS timeouts. How does the Service Bus trigger handle this?
    *   *Answer:* If the Java function throws an exception, the Service Bus trigger automatically abandons the message. Service Bus will retry delivering the message up to the `MaxDeliveryCount` limit before moving it to the Dead-Letter Queue.