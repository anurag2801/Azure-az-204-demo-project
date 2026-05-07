# Fin-API Notification Service Architecture & Setup Guide

This document outlines the architecture and setup for the Fin-API notification consumer service. This service is built using Java-based Azure Functions and is responsible for listening to an Azure Service Bus queue and sending welcome emails to users via Azure Communication Services.

## 1. Architecture Overview

The system uses an asynchronous, event-driven architecture. 
1. Your **Spring Boot API** (Producer) accepts a user registration and drops a JSON message into an Azure Service Bus Queue.
2. The **Azure Function** (Consumer) is triggered instantly by that new message.
3. The Function extracts the user's name and email, and uses **Azure Communication Services** to send a welcome email.

This decoupled design ensures that your Spring Boot API remains fast (it doesn't wait for the email to send) and highly reliable (if the email service is down, the message stays safely in the queue until the Function can process it).

---

## 2. Azure Services Used & Why They Are Required

### A. Azure Functions (Serverless Compute)
* **What it is:** A serverless compute service that lets you run event-triggered code without having to provision or manage infrastructure.
* **Why it's required:** It acts as the "glue" that binds the queue and the email service together. It runs the Java code (`ServiceBusQueueTriggerJava.java`) only when a message arrives, meaning you only pay for the exact milliseconds the code is executing.
* **Key Configuration:** Requires `FUNCTIONS_WORKER_RUNTIME` set to `java`, and specific connection strings to talk to the other services.

### B. Azure Service Bus (Message Broker)
* **What it is:** A highly reliable enterprise message broker.
* **Why it's required:** It holds the `registration-notifications` queue. It guarantees message delivery. If the Azure Function crashes while sending an email, the Service Bus will automatically retry sending the message later.
* **Key Configuration:** Requires a Primary Connection String. The Java code uses the `@ServiceBusQueueTrigger` annotation to bind to this specific queue.

### C. Azure Communication Services (ACS) & Email Communication Services
* **What it is:** A set of cloud-based APIs for video, voice, SMS, and Email. 
* **Why it's required:** We use the ACS Java SDK to programmatically construct and send the welcome emails to the users. 
* **Key Configuration:** Requires an ACS Connection String and a provisioned, verified "MailFrom" domain address (e.g., `DoNotReply@<your-domain>.azurecomm.net`). *Crucially, the Email Domain must be explicitly linked to the main ACS resource in the Azure Portal.*

### D. Azure Storage Account
* **What it is:** Microsoft's cloud storage solution (Blob, Queue, Table, File).
* **Why it's required:** **Azure Functions cannot run without a Storage Account.** The internal Function runtime uses this storage account to manage trigger states (knowing which messages have been read), store function execution logs, and hold the compiled Java `.jar` file when deployed to the cloud.
* **Key Configuration:** Requires the `AzureWebJobsStorage` connection string.

---

## 3. Local Development Setup Guide

To run and test this Azure Function on your local machine (macOS/Windows) without deploying it to the cloud, follow these steps.

### Prerequisites
1. **Java 8 (JDK 1.8):** Must be installed.
2. **Maven:** Must be installed.
3. **Azure Functions Core Tools (v4):** The local emulator for Azure Functions.
   * *Mac (Homebrew):* `brew tap azure/functions && brew install azure-functions-core-tools@4`
   * *Windows/Mac (npm):* `npm i -g azure-functions-core-tools@4 --unsafe-perm true`
4. **IntelliJ IDEA:** With the "Azure Toolkit for IntelliJ" plugin installed.

### Step 1: Create `local.settings.json`
The local Azure Functions runtime looks for a file named `local.settings.json` to load environment variables. This file is ignored by `.gitignore` to prevent leaking secrets.

Create this file in the root of your project (`fin-function/local.settings.json`) and populate it with your actual Azure credentials:

```json
{
  "IsEncrypted": false,
  "Values": {
    "AzureWebJobsStorage": "UseDevelopmentStorage=true",
    "FUNCTIONS_WORKER_RUNTIME": "java",
    "ServiceBusConnection": "Endpoint=sb://<your-service-bus>.servicebus.windows.net/;SharedAccessKeyName=RootManageSharedAccessKey;SharedAccessKey=<your-key>",
    "ACS_CONNECTION_STRING": "endpoint=https://<your-acs-resource>.communication.azure.com/;accesskey=<your-acs-key>",
    "ACS_SENDER_EMAIL": "DoNotReply@<your-domain>.azurecomm.net"
  }
}
```
*(Note: `UseDevelopmentStorage=true` tells the local runtime to emulate the required storage account locally. You can also use an actual Azure Storage connection string here).*

### Step 2: Configure `JAVA_HOME` in IntelliJ (Crucial for Mac users)
The Azure Functions Core Tools need to know exactly where your Java 8 JDK is located.

1. Find your Java 8 Home path by running this in your terminal:
   `/usr/libexec/java_home -v 1.8`
   *(Example output: `/Library/Java/JavaVirtualMachines/zulu-8.jdk/Contents/Home`)*
2. In IntelliJ, open the **Run/Debug Configurations** for your Azure Function.
3. Find the **Environment variables** field.
4. Add a new variable:
   * **Name:** `JAVA_HOME`
   * **Value:** *(Paste the exact path from Step 1)*
5. Click Apply and OK.

### Step 3: Run the Function
1. Click the green **Run** or **Debug** button in IntelliJ.
2. The terminal will start the Azure Functions Core Tools. You should see an ASCII art lightning bolt and a list of your initialized functions.
3. The Function is now actively listening to your live Azure Service Bus queue.

---

## 4. Production Deployment & Configuration Guide

When you deploy your code to Azure, the `local.settings.json` file is completely ignored. You must configure the Function App in the Azure Portal to ensure it has the correct connection strings and runtime environment to execute.

### Step 1: Deploy from IntelliJ
1. Right-click the `fin-function` project root in IntelliJ.
2. Select **Azure** -> **Deploy to Azure Functions**.
3. Select your target Function App (or create a new one using the `+` button).
4. Click **Run**. IntelliJ will compile the `.jar` and push it to Azure.

### Step 2: Configure Production Environment Variables
Once deployed, the cloud Function App needs the credentials to connect to Service Bus, ACS, and Storage.

1. Go to the Azure Portal (portal.azure.com).
2. Navigate to your deployed **Function App**.
3. On the left-hand menu, under the **Settings** section, click on **Environment variables** (or **Configuration** in older portal layouts).
4. Under the **App settings** tab, click **+ Add** to add the following four critical connection strings:

**1. Storage Account Connection (Required for Function to start)**
* **Name:** `AzureWebJobsStorage`
* **Value:** *(Paste the Connection String from your dedicated Azure Storage Account -> Access Keys).*

**2. Service Bus Connection (Required to listen to the Queue)**
* **Name:** `ServiceBusConnection`
* **Value:** *(Paste the Primary Connection String from your Service Bus Namespace -> Shared access policies).*

**3. Azure Communication Services Connection (Required for Email)**
* **Name:** `ACS_CONNECTION_STRING`
* **Value:** *(Paste the Connection string from your main Communication Services resource -> Keys).*

**4. Verified Sender Email Address**
* **Name:** `ACS_SENDER_EMAIL`
* **Value:** *(Paste the `MailFrom` address provisioned in your Email Communication Services domain).*

### Step 3: Save and Verify
1. After adding all four variables, click the **Save** (or Apply) button at the top of the Environment variables page.
2. The Function App will automatically restart to apply the new configuration.
3. On the left menu, click **Log stream**.
4. Send a test JSON message to your Service Bus queue. You should see the live logs indicating a successful email send, proving your production configuration is perfectly aligned!
