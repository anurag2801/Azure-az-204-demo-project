# Fin-API: Azure Services & Infrastructure Configuration

This document outlines the cloud infrastructure required to run the Fin-API notification service. It details how to configure the services in the Azure Portal and troubleshoots the most common deployment issues.

---

## 1. Required Azure Services

### A. Azure Storage Account
**Why it's needed:** An Azure Function app *cannot exist* without a storage account. The Function runtime uses Azure Blob storage to store the compiled `.jar` file of your code, Azure Tables to manage state, and Azure Queues/Files for internal logging and scaling mechanisms.
**Configuration:** Requires the `AzureWebJobsStorage` connection string.

### B. Azure Service Bus
**Why it's needed:** A high-throughput message broker that decouples your Spring Boot application (Producer) from your Email processing logic (Consumer). It guarantees delivery; if the function is down, messages safely wait in the queue.
**Configuration:** Requires a shared access policy connection string.

### C. Azure Communication Services (ACS) & Email Services
**Why it's needed:** A set of APIs for cloud communication. The Email capability specifically requires two linked resources:
1. **Email Communication Services:** Handles domain verification and sender reputation.
2. **Communication Services:** The main hub that provides the API keys and routing.
**Configuration:** Requires an ACS connection string and a provisioned "MailFrom" domain address.

---

## 2. Portal Configuration Guide

When you deploy code from IntelliJ to Azure, your `local.settings.json` is **ignored**. You must configure these variables directly in the Azure Portal.

1. Navigate to your **Function App** in the Azure Portal.
2. Go to **Settings** -> **Environment variables** (or Configuration).
3. Under **App settings**, add the following key-value pairs:

| Setting Name | Where to find the Value |
| :--- | :--- |
| `AzureWebJobsStorage` | Go to your **Storage Account** -> **Access keys** -> Copy `Connection string` |
| `ServiceBusConnection` | Go to your **Service Bus** -> **Shared access policies** -> `RootManageSharedAccessKey` -> Copy `Primary Connection String` |
| `ACS_CONNECTION_STRING` | Go to your main **Communication Services** resource -> **Keys** -> Copy `Connection string` |
| `ACS_SENDER_EMAIL` | Go to your **Email Communication Services** resource -> **Provision domains** -> Click your domain -> Copy `MailFrom address` |

*Note: You must click **Save/Apply** after adding these settings, which will restart the Function App.*

---

## 3. Common Issues & Troubleshooting

### Issue 1: Storage Account Missing
**Error Log:** `"azure.functions.webjobs.storage":{"status":"Unhealthy","description":"Unable to create client for AzureWebJobsStorage"}`
**Why it happens:** The Function App has lost connection to its mandatory storage account, or the connection string is missing from the App Settings.
**How to fix:** Ensure `AzureWebJobsStorage` is defined in the Function App's Environment Variables and contains a valid Storage Account connection string.

### Issue 2: Service Bus Connection Missing
**Error Log:** `System.InvalidOperationException: Service Bus account connection string with name 'ServiceBusConnection' does not exist in the settings.`
**Why it happens:** The `@ServiceBusQueueTrigger` annotation in your Java code is explicitly looking for an environment variable named `ServiceBusConnection`, but it cannot find it in the Portal.
**How to fix:** Add the `ServiceBusConnection` setting to the Function App's Environment Variables. Ensure the spelling exactly matches the code.

### Issue 3: Local Development "No Core Tools Found"
**Error Log:** `Failed to get version of Azure Functions Core Tools(null). No Azure Functions Core Tools found.`
**Why it happens:** IntelliJ cannot find the local Azure Functions emulator (`func`) on your machine.
**How to fix:**
1. Install it via Homebrew (`brew tap azure/functions && brew install azure-functions-core-tools@4`).
2. If IntelliJ still fails to find it on a Mac, find the absolute path (`which func`) and point IntelliJ to the actual executable deep inside the Homebrew `Cellar` directory via IntelliJ Settings -> Tools -> Azure -> Functions.

### Issue 4: Local Development "JAVA_HOME Not Found" (Mac Silicon)
**Error Log:** `An error occurred trying to start process '%JAVA_HOME%/bin/java' ... No such file or directory.`
**Why it happens:** The Azure Core Tools cannot automatically detect where Java 8 is installed on your Mac, so it tries to use the literal string `%JAVA_HOME%`.
**How to fix:**
1. Find your Java home path using `/usr/libexec/java_home -v 1.8`.
2. Do **not** use the `/usr/bin/java` executable path. You must use the `Home` directory (e.g., `/Library/Java/JavaVirtualMachines/zulu-8.jdk/Contents/Home`).
3. Add this path as a `JAVA_HOME` environment variable inside the IntelliJ Run/Debug Configuration for the function.
