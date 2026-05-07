package com.example.storageservice.controller;

import com.example.storageservice.entity.FileMetadata;
import com.example.storageservice.repository.FileMetadataRepository;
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

    @Autowired
    private ResourceLoader resourceLoader;

    @Autowired
    private FileMetadataRepository fileMetadataRepository;

    @Value("${azure.storage.container-name:mycontainer}")
    private String containerName;

    @GetMapping("/read/{fileName}")
    public String readBlobFile(@PathVariable String fileName) throws IOException {
        Resource blobFile = resourceLoader.getResource("azure-blob://" + containerName + "/" + fileName);
        return StreamUtils.copyToString(
                blobFile.getInputStream(),
                Charset.defaultCharset());
    }

    @PostMapping("/write/{fileName}")
    public String writeBlobFile(@PathVariable String fileName, @RequestBody String data) throws IOException {
        String blobUri = "azure-blob://" + containerName + "/" + fileName;
        Resource blobFile = resourceLoader.getResource(blobUri);
        
        // Write file to Azure Blob Storage
        try (OutputStream os = ((WritableResource) blobFile).getOutputStream()) {
            os.write(data.getBytes());
        }

        // Save metadata to Azure SQL Database
        FileMetadata metadata = new FileMetadata();
        metadata.setFileName(fileName);
        metadata.setBlobUrl(blobUri);
        metadata.setFileSize((long) data.getBytes().length);
        metadata.setUploadTime(LocalDateTime.now());
        
        fileMetadataRepository.save(metadata);

        return "File was uploaded to Blob Storage and metadata was saved to DB successfully!";
    }
}
