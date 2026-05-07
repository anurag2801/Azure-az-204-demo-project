package com.example.storageservice.controller;

import com.example.storageservice.entity.FileMetadata;
import com.example.storageservice.repository.FileMetadataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.WritableResource;
import org.springframework.web.bind.annotation.*;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/blob")
public class BlobController {

    private static final Logger logger = LoggerFactory.getLogger(BlobController.class);

    @Autowired
    private ResourceLoader resourceLoader;

    @Autowired
    private FileMetadataRepository fileMetadataRepository;

    @Value("${azure.storage.container-name:mycontainer}")
    private String containerName;

    @GetMapping("/read/{fileName}")
    public String readBlobFile(@PathVariable String fileName) throws IOException {
        logger.info("Attempting to read file: {} from container: {}", fileName, containerName);
        Resource blobFile = resourceLoader.getResource("azure-blob://" + containerName + "/" + fileName);
        try {
            String content = StreamUtils.copyToString(
                    blobFile.getInputStream(),
                    Charset.defaultCharset());
            logger.info("Successfully read file: {}", fileName);
            return content;
        } catch (IOException e) {
            logger.error("Error reading file: {}", fileName, e);
            throw e;
        }
    }

    @PostMapping("/write/{fileName}")
    public String writeBlobFile(@PathVariable String fileName, @RequestBody String data) throws IOException {
        String blobUri = "azure-blob://" + containerName + "/" + fileName;
        logger.info("Attempting to write file: {} to URI: {}", fileName, blobUri);
        Resource blobFile = resourceLoader.getResource(blobUri);
        
        // Write file to Azure Blob Storage
        try (OutputStream os = ((WritableResource) blobFile).getOutputStream()) {
            os.write(data.getBytes());
            logger.debug("Successfully wrote data to Blob Storage for file: {}", fileName);
        } catch (IOException e) {
            logger.error("Error writing file to Blob Storage: {}", fileName, e);
            throw e;
        }

        // Save metadata to Azure SQL Database
        try {
            FileMetadata metadata = new FileMetadata();
            metadata.setFileName(fileName);
            metadata.setBlobUrl(blobUri);
            metadata.setFileSize((long) data.getBytes().length);
            metadata.setUploadTime(LocalDateTime.now());
            
            fileMetadataRepository.save(metadata);
            logger.info("Successfully saved metadata for file: {}", fileName);
        } catch (Exception e) {
            logger.error("Error saving metadata for file: {}", fileName, e);
            throw e;
        }

        return "File was uploaded to Blob Storage and metadata was saved to DB successfully!";
    }
}
