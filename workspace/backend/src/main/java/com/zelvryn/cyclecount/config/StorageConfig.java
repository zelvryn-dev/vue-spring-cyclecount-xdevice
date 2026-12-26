package com.zelvryn.cyclecount.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    private final Path uploadRoot;

    public StorageConfig(@Value("${app.upload-dir:/tmp/cyclecount-uploads}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to initialize upload directory: " + this.uploadRoot, ex);
        }
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }
}
