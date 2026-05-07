package org.example.functions;

import com.microsoft.azure.functions.annotation.*;
import com.microsoft.azure.functions.*;
import com.azure.communication.email.*;
import com.azure.communication.email.models.*;
import org.json.JSONObject;

public class ServiceBusQueueTriggerJava {

    @FunctionName("RegistrationNotificationTrigger")
    public void run(
            @ServiceBusQueueTrigger(
                    name = "message",
                    queueName = "registration-notifications",
                    connection = "ServiceBusConnection"
            )
            String message,
            final ExecutionContext context
    ) {
        context.getLogger().info("========================================");
        context.getLogger().info("Notification Function Triggered!");
        context.getLogger().info("Raw Message received from Service Bus: " + message);

        try {
            // 1. Parse the JSON message sent by the Spring Boot API
            context.getLogger().info("Parsing JSON payload...");
            JSONObject json = new JSONObject(message);
            String name = json.getString("name");
            String email = json.getString("email");
            
            context.getLogger().info("Successfully parsed. Name: " + name + ", Email: " + email);

            context.getLogger().info("Fetching ACS Connection String from Environment Variables...");
            String acsConnectionString = System.getenv("ACS_CONNECTION_STRING");
            
            if (acsConnectionString == null || acsConnectionString.isEmpty()) {
                context.getLogger().severe("CRITICAL ERROR: ACS_CONNECTION_STRING is missing!");
                throw new RuntimeException("ACS_CONNECTION_STRING environment variable is not set.");
            }

            // 2. Send the Email via Azure Communication Services
            context.getLogger().info("Initiating Email Send process...");
            sendEmail(acsConnectionString, email, name, context);

            context.getLogger().info("Function execution completed successfully.");
            context.getLogger().info("========================================");

        } catch (Exception e) {
            context.getLogger().severe("Failed to process notification: " + e.getMessage());
            e.printStackTrace();
            // Throwing an exception tells Service Bus to retry the message
            throw new RuntimeException(e);
        }
    }

    private void sendEmail(String connectionString, String toAddress, String name, ExecutionContext context) {
        context.getLogger().info("Fetching ACS Sender Email from Environment Variables...");
        String senderEmail = System.getenv("ACS_SENDER_EMAIL");
        
        if (senderEmail == null || senderEmail.isEmpty()) {
            context.getLogger().severe("CRITICAL ERROR: ACS_SENDER_EMAIL is missing!");
            throw new RuntimeException("ACS_SENDER_EMAIL environment variable is not set.");
        }

        context.getLogger().info("Initializing Azure Email Client...");
        // Initialize the Email Client
        EmailClient emailClient = new EmailClientBuilder()
                .connectionString(connectionString)
                .buildClient();

        context.getLogger().info("Building Email Message... Sender: " + senderEmail + " | Recipient: " + toAddress);
        EmailMessage emailMessage = new EmailMessage()
                .setSenderAddress(senderEmail)
                .setToRecipients(toAddress)
                .setSubject("Welcome to Fin-API!")
                .setBodyPlainText("Hello " + name + ",\n\nWelcome to our platform! Your registration was successful.");

        // Send the email
        context.getLogger().info("Sending request to Azure Communication Services...");
        emailClient.beginSend(emailMessage).waitForCompletion();

        context.getLogger().info("SUCCESS! Azure Communication Email sent successfully to " + toAddress);
    }
}
