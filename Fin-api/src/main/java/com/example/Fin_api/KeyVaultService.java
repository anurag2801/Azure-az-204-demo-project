package com.example.Fin_api;

import com.azure.security.keyvault.secrets.SecretClient;
import com.azure.security.keyvault.secrets.models.KeyVaultSecret;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class KeyVaultService {

    private static final Logger logger = LoggerFactory.getLogger(KeyVaultService.class);
    
    // ANSI color codes for logging
    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_CYAN = "\u001B[36m";

    @Autowired
    private SecretClient secretClient;

    public String getSecret(String secretName) {
        try {
            logger.debug("Fetching secret '{}' from Azure Key Vault", secretName);
            KeyVaultSecret secret = secretClient.getSecret(secretName);
            logger.info(ANSI_CYAN + "Successfully fetched secret '{}' from Azure Key Vault" + ANSI_RESET, secretName);
            return secret.getValue();
        } catch (Exception e) {
            logger.error("Failed to fetch secret '{}' from Azure Key Vault", secretName, e);
            throw e;
        }
    }
}
