package com.example.Fin_api;

import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GraphConfig {

    @Value("${azure.entra.client-id}")
    private String clientId;

    @Value("${azure.entra.tenant-id}")
    private String tenantId;

    // Name of the secret in Azure Key Vault
    private static final String CLIENT_SECRET_NAME = "entra-client-secret";

    @Bean
    public GraphServiceClient graphServiceClient(KeyVaultService keyVaultService) {
        // 1. Authenticate the Spring Boot App by fetching the secret from Key Vault
        String clientSecret = keyVaultService.getSecret(CLIENT_SECRET_NAME);
        
        ClientSecretCredential credential = new ClientSecretCredentialBuilder()
                .clientId(clientId)
                .tenantId(tenantId)
                .clientSecret(clientSecret)
                .build();

        // 2. Build and return the Graph client with default directory scopes
        return new GraphServiceClient(credential, "https://graph.microsoft.com/.default");
    }
}
