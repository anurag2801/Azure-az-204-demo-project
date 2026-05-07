package com.example.Fin_api;

import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.microsoft.aad.msal4j.PublicClientApplication;
import com.microsoft.aad.msal4j.UserNamePasswordParameters;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.graph.models.PasswordProfile;
import com.microsoft.graph.models.User;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    
    // ANSI color codes for logging
    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_GREEN = "\u001B[32m";

    private final GraphServiceClient graphClient;

    @Value("${azure.entra.tenant-domain}")
    private String tenantDomain;

    @Value("${azure.entra.tenant-id}")
    private String tenantId;

    @Value("${azure.entra.client-id}")
    private String clientId;

    public AuthService(GraphServiceClient graphClient) {
        this.graphClient = graphClient;
    }

    @Autowired
    ServiceBusSenderClient serviceBusSenderClient;

    public String createUserInEntraId(Map<String, String> payload) {
        String name = payload.get("name");
        String email = payload.get("email");
        String phone = payload.get("phone");
        String rawPassword = payload.get("password");

        logger.debug("Creating user with email: {}", email);

        // Format the alias (e.g., anurag@gmail.com -> anurag)
        String mailNickname = email.split("@")[0].replaceAll("[^a-zA-Z0-9]", "");

        // Construct the strict User Principal Name
        String userPrincipalName = mailNickname + "@" + tenantDomain;

        logger.debug("Generated UserPrincipalName: {}", userPrincipalName);

        // 1. Set up the password profile
        PasswordProfile passwordProfile = new PasswordProfile();
        passwordProfile.setPassword(rawPassword);
        passwordProfile.setForceChangePasswordNextSignIn(false);

        // 2. Map the data to the Microsoft Graph User object
        User user = new User();
        user.setAccountEnabled(true);
        user.setDisplayName(name);
        user.setMailNickname(mailNickname);
        user.setUserPrincipalName(userPrincipalName);
        user.setPasswordProfile(passwordProfile);
        user.setMobilePhone(phone);



        // 3. Send the HTTP POST request to Microsoft Graph
        logger.debug("Sending user creation request to Microsoft Graph for UPN: {}", userPrincipalName);
        User createdUser = graphClient.users().post(user);
        logger.info(ANSI_GREEN + "Successfully created user in Microsoft Graph with ID: {}" + ANSI_RESET, createdUser.getId());

        // 4. Format a JSON message to send to the queue
        String messagePayload = String.format(
                "{\"userId\": \"%s\", \"email\": \"%s\", \"phone\": \"%s\", \"name\": \"%s\"}",
                createdUser.getId(), email, phone, name
        );

        logger.debug("Prepared message for Service Bus: {}", messagePayload);

        try {
            logger.info("Attempting to send message to Azure Service Bus Queue for user: {}", createdUser.getId());
            // 5. Drop the message into the Service Bus Queue
            ServiceBusMessage message = new ServiceBusMessage(messagePayload);
            serviceBusSenderClient.sendMessage(message);
            logger.info(ANSI_GREEN + "Successfully sent registration message to Azure Service Bus Queue for user: {}" + ANSI_RESET, createdUser.getId());
        } catch (Exception e) {
            logger.error("Failed to send message to Azure Service Bus Queue for user: {}. Error: {}", createdUser.getId(), e.getMessage(), e);
            // We might not want to throw the exception here if we still want the user registration to be considered "successful"
            // even if the notification fails. For now, we just log the error.
        }

        return createdUser.getId();
    }

    public String authenticateUserWithEntraId(String email, String password) throws Exception {
        String authority = "https://login.microsoftonline.com/" + tenantId;
        
        // Scope for the API you want to access, or just User.Read for general sign-in
        // Often for custom APIs it's api://<client-id>/access_as_user
        Set<String> scopes = Collections.singleton("User.Read");

        PublicClientApplication pca = PublicClientApplication.builder(clientId)
                .authority(authority)
                .build();

        logger.debug("Attempting to acquire token from Entra ID for user: {}", email);
        
        // Warning: ROPC (Resource Owner Password Credentials) flow is generally not recommended
        // by Microsoft for modern applications, but used here per requirements for backend auth.
        UserNamePasswordParameters parameters = UserNamePasswordParameters.builder(
                scopes, email, password.toCharArray()).build();

        IAuthenticationResult result = pca.acquireToken(parameters).join();

        if (result != null) {
            logger.info(ANSI_GREEN + "Successfully acquired token from Entra ID for user: {}" + ANSI_RESET, email);
//            return result.accessToken();
            return result.idToken();
        } else {
            logger.error("Failed to acquire token from Entra ID for user: {}", email);
            throw new Exception("Failed to acquire token from Entra ID");
        }
    }
}
