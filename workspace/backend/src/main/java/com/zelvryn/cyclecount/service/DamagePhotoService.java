package com.zelvryn.cyclecount.service;

import com.zelvryn.cyclecount.config.StorageConfig;
import com.zelvryn.cyclecount.dto.DamagePhotoResponse;
import com.zelvryn.cyclecount.repository.CycleCountRepository;
import com.zelvryn.cyclecount.repository.DamagePhotoRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DamagePhotoService {

    private final CycleCountRepository countRepository;
    private final DamagePhotoRepository photoRepository;
    private final StorageConfig storageConfig;

    public DamagePhotoService(
            CycleCountRepository countRepository,
            DamagePhotoRepository photoRepository,
            StorageConfig storageConfig
    ) {
        this.countRepository = countRepository;
        this.photoRepository = photoRepository;
        this.storageConfig = storageConfig;
    }

    public List<DamagePhotoResponse> listPhotos(long countItemId) {
        ensureItemExists(countItemId);
        return photoRepository.findByCountItemId(countItemId);
    }

    @Transactional
    public DamagePhotoResponse uploadPhoto(
            long countItemId,
            MultipartFile file,
            String damageNote,
            String uploadedBy
    ) {
        ensureItemExists(countItemId);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Damage photo file must not be empty");
        }

        byte[] payload;
        try {
            payload = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read uploaded photo bytes", ex);
        }

        String originalName = sanitizeFilename(file.getOriginalFilename());
        String contentType = (file.getContentType() == null || file.getContentType().isBlank())
                ? "application/octet-stream"
                : file.getContentType();
        String sha256Hex = sha256(payload);
        String storedName = countItemId + "_" + UUID.randomUUID() + "_" + originalName;
        Path destination = storageConfig.getUploadRoot().resolve(storedName).normalize();

        try {
            Files.write(destination, payload);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist uploaded damage photo", ex);
        }

        String safeNote = damageNote == null ? "" : damageNote.trim();
        String safeUploader = (uploadedBy == null || uploadedBy.isBlank()) ? "warehouse-operator" : uploadedBy.trim();

        return photoRepository.insert(
                countItemId,
                originalName,
                contentType,
                payload.length,
                sha256Hex,
                destination.toString(),
                safeNote,
                safeUploader
        );
    }

    private void ensureItemExists(long countItemId) {
        if (countRepository.findById(countItemId).isEmpty()) {
            throw new NotFoundException("Cycle count item not found: " + countItemId);
        }
    }

    private String sanitizeFilename(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return "damage-photo.bin";
        }
        String base = Path.of(rawName).getFileName().toString();
        return base.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private String sha256(byte[] payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(payload));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 digest unavailable", ex);
        }
    }
}
