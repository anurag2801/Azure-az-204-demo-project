package com.example.Fin_api;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ServiceBusConfig {

    // Name of the secret in Azure Key Vault
    private static final String CONNECTION_STRING_SECRET_NAME = "servicebus-connection-string";

    @Value("${azure.servicebus.queue-name}")
    private String queueName;

    @Bean
    public ServiceBusSenderClient serviceBusSenderClient(KeyVaultService keyVaultService) {
        String connectionString = keyVaultService.getSecret(CONNECTION_STRING_SECRET_NAME);
        
        return new ServiceBusClientBuilder()
                .connectionString(connectionString)
                .sender()
                .queueName(queueName)
                .buildClient();
    }
}
