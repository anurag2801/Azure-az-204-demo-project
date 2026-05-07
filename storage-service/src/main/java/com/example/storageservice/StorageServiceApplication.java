package com.example.storageservice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
// import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
// @EnableDiscoveryClient
public class StorageServiceApplication {

    private static final Logger logger = LoggerFactory.getLogger(StorageServiceApplication.class);

	public static void main(String[] args) {
        logger.info("Starting StorageServiceApplication...");
		SpringApplication.run(StorageServiceApplication.class, args);
        logger.info("StorageServiceApplication started successfully.");
	}

}
