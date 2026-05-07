# Azure Services Configuration & Architecture Guide
**Target Audience:** Developers & Cloud Engineers (AZ-204 Exam Preparation Level)

This document provides a comprehensive, step-by-step guide on how the Azure services for the `Fin-api` project are provisioned, configured, and secured.

---

## 1. Microsoft Entra ID (formerly Azure Active Directory)
**Purpose:** Acts as the Identity Provider (IdP). The application uses Entra ID to create and manage user accounts (B2C/B2B flows). 

### Configuration Steps:
1. **App Registration (Service Principal Creation):**
   - Navigate to **Microsoft Entra ID** > **App registrations** > **New registration**.
   - **Name:** `Fin-API-App` (or similar).
   - **Supported account types:** Accounts in this organizational directory only (Single tenant).
   - Click **Register**.
2. **Retrieve Identifiers:**
   - From the App Overview, note the **Application (client) ID** and **Directory (tenant) ID**.
3. **Generate Credentials (Client Secret):**
   - Go to **Certificates & secrets** > **Client secrets** > **New client secret**.
   - Add a description and expiration (e.g., 6 months).
   - **CRITICAL AZ-204 NOTE:** Copy the secret **Value** immediately. It is never shown again.
4. **Grant API Permissions (Microsoft Graph):**
   - Go to **API permissions** > **Add a permission** > **Microsoft Graph**.
   - Select **Application permissions** (since the backend runs as a daemon service, not on behalf of a logged-in user).
   - Search for and select: `User.ReadWrite.All` (Allows creating and managing users).
   - **CRITICAL AZ-204 NOTE:** Click **Grant admin consent for [Directory Name]**. Application permissions *always* require global admin consent.
5. **Enable Public Client Flows (For ROPC Login):**
   - Since this application uses the Resource Owner Password Credentials (ROPC) flow to programmatically generate tokens using a username/password, public client flows must be allowed.
   - Go to **Authentication** > Scroll to **Advanced settings**.
   - Under **Allow public client flows**, set "Enable the following mobile and desktop flows" to **Yes**.
6. **Disable Multi-Factor Authentication (MFA) for API Users:**
   - **Important Limitation:** The ROPC flow (used by the Spring Boot backend) *cannot* handle MFA prompts or password reset requests.
   - If Entra ID tries to ask the user for an SMS code or Authenticator app approval, your Spring Boot app will crash with an authentication error.
   - **To fix this:** You must ensure that the "Security Defaults" or "Conditional Access Policies" in your Entra ID tenant are not forcing MFA for the specific users who will log in through this API.
   - **How to check and disable this in the Azure Portal:**
     - Navigate to the main **Microsoft Entra ID** overview page.
     - Scroll down the left menu and select **Properties**.
     - Look for the link at the bottom of the page that says **Manage Security defaults**.
     - A side panel will open. Ensure **Enable Security defaults** is set to **No**. *(Note: In a true production environment, rather than disabling security defaults globally, you would use Conditional Access Policies to exclude specific service accounts, but disabling defaults is required for basic ROPC testing).*

---

## 2. Azure Key Vault
**Purpose:** Securely store and tightly control access to tokens, passwords, certificates, and API keys.

### Configuration Steps:
1. **Create the Key Vault:**
   - Navigate to **Key Vaults** > **Create**.
   - Choose Resource Group and Region.
   - **Pricing Tier:** Standard (Premium includes HSM-backed keys, not needed here).
   - **Permission Model (AZ-204 Focus):** Choose **Azure role-based access control (RBAC)**. RBAC is the modern Azure standard, replacing the older "Vault access policy" model.
   - Click **Review + Create**.
2. **Assign RBAC Roles (Data Plane Access):**
   - Azure separates Management Plane (who can delete the vault) from Data Plane (who can read secrets).
   - Navigate to **Access control (IAM)** > **Add role assignment**.
   - **Role 1: `Key Vault Secrets Officer`**: Assign this to administrators (or yourself) to *create, update, and delete* secrets.
   - **Role 2: `Key Vault Secrets User`**: Assign this to the Application's Managed Identity (or your local CLI identity) to *read* secrets.
3. **Add Secrets:**
   - Navigate to **Secrets** > **Generate/Import**.
   - Secret 1: Name = `entra-client-secret`, Value = [Your App Registration Secret].
   - Secret 2: Name = `servicebus-connection-string`, Value = [Your Service Bus Connection String].

---

## 3. Azure Service Bus
**Purpose:** Highly reliable enterprise message broker. Decouples the user creation process from downstream actions (like sending emails/SMS via Azure Functions).

### Configuration Steps:
1. **Create the Namespace:**
   - Navigate to **Service Bus** > **Create**.
   - **Pricing Tier (AZ-204 Focus):** `Basic` (Supports Queues only). `Standard` supports Topics (Pub/Sub). `Premium` provides resource isolation. Choose Basic or Standard.
2. **Create the Queue:**
   - Open the Namespace > **Entities** > **Queues** > **+ Queue**.
   - **Name:** `registration-notifications`.
   - Leave defaults for Max size, TTL (Time to Live), and Lock Duration.
3. **Generate Shared Access Signature (SAS) Policies:**
   - Service Bus uses SAS keys for authentication.
   - Go to **Settings** > **Shared access policies**.
   - Select the default `RootManageSharedAccessKey` (or create a new one with only `Send` claims for least privilege).
   - Copy the **Primary Connection String**. This is what is stored in Key Vault.

---

## General AZ-204 Architectural Concepts Applied
* **Decoupling:** The API doesn't send emails directly. It drops a message in the Service Bus, allowing the downstream Azure Function to handle retries, failures, and scaling independently.
* **Zero-Trust Security:** No secrets are hardcoded in the codebase. Azure Key Vault acts as the single source of truth.
* **Identity-Based Authentication:** Utilizing `DefaultAzureCredential` ensures that the app authenticates to Key Vault using Azure RBAC (Managed Identities in production, Azure CLI locally) rather than passing around Key Vault passwords.