# Fin-API: Code and SDK Documentation

This document breaks down the Java codebase for the Fin-API notification consumer. It explains the core logic, the libraries (SDKs) used, and how they interact with Azure.

## 1. Core Logic Overview

The main entry point of this service is the `ServiceBusQueueTriggerJava.java` class. 

This class does not contain a standard `main` method. Instead, it relies on the **Azure Functions Runtime** to invoke the `run` method automatically whenever a new message arrives in the connected Service Bus queue.

### The Execution Flow
1. **Trigger:** A message arrives in the `registration-notifications` queue.
2. **Invocation:** The Function runtime calls the `run` method, passing the message as a raw `String`.
3. **Parsing:** The JSON string is parsed to extract the user's `name` and `email`.
4. **Credential Fetching:** The code dynamically pulls the Azure Communication Services (ACS) connection string and sender email from the environment variables.
5. **Action:** It calls the `sendEmail` helper method, which uses the ACS SDK to dispatch the welcome email.

---

## 2. Maven Dependencies (SDKs) & Their Purposes

The project relies on specific libraries defined in the `pom.xml`. Here is the detailed breakdown of each SDK:

### A. `azure-functions-java-library`
```xml
<dependency>
    <groupId>com.microsoft.azure.functions</groupId>
    <artifactId>azure-functions-java-library</artifactId>
    <version>3.0.0</version>
</dependency>
```
* **Purpose:** This is the core SDK required to build Azure Functions in Java. It provides the annotations and context objects that tie your Java code to the Azure serverless ecosystem.
* **Key Classes Used:**
  * `@FunctionName("RegistrationNotificationTrigger")`: Exposes this method as a function to the Azure runtime.
  * `@ServiceBusQueueTrigger`: Binds the function's parameter (`String message`) to a specific Service Bus queue. It automatically handles the connection, listening, and message acknowledgment (ACK).
  * `ExecutionContext context`: Provides a context object from the runtime. We use `context.getLogger()` to stream logs directly into the Azure Portal's Log Stream and Application Insights.

### B. `json` (org.json)
```xml
<dependency>
    <groupId>org.json</groupId>
    <artifactId>json</artifactId>
    <version>20231013</version>
</dependency>
```
* **Purpose:** A lightweight library used for parsing standard JSON strings into Java objects.
* **Usage in Code:** Service Bus passes the message as a raw string. We wrap it in `new JSONObject(message)` to easily extract data using `.getString("email")` and `.getString("name")`.

### C. `azure-communication-email`
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-communication-email</artifactId>
    <version>1.0.8</version>
</dependency>
```
* **Purpose:** Microsoft's official SDK for interacting with Azure Communication Services (Email). It abstracts away the complex REST API calls required to send an email.
* **Key Classes Used:**
  * `EmailClientBuilder`: A factory class to construct the client using your secret connection string.
  * `EmailClient`: The authenticated client used to dispatch commands to Azure.
  * `EmailMessage`: A fluent-builder object used to construct the email payload (Sender, Recipient, Subject, and Body).
  * `beginSend().waitForCompletion()`: Dispatches the email asynchronously and blocks until Azure confirms the email was successfully accepted for delivery.

---

## 3. Environment Variables Integration

A critical design pattern in this code is **Configuration via Environment**. No secrets are hardcoded.

The code uses `System.getenv("VARIABLE_NAME")` to pull settings dynamically.
* **Local Run:** `System.getenv()` pulls from `local.settings.json`.
* **Azure Run:** `System.getenv()` pulls from the Function App's Application Settings in the Azure Portal.

Variables required by the code:
* `ACS_CONNECTION_STRING`: Used to authenticate `EmailClientBuilder`.
* `ACS_SENDER_EMAIL`: Used as the "From" address in `EmailMessage`.
* `ServiceBusConnection`: *Note: This is never called explicitly via `System.getenv()`. Instead, the `@ServiceBusQueueTrigger(connection = "ServiceBusConnection")` annotation tells the runtime to fetch it automatically.*
