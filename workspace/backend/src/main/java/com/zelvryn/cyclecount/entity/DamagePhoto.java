package com.zelvryn.cyclecount.entity;

import java.time.OffsetDateTime;

public record DamagePhoto(
        long id,
        long countItemId,
        String fileName,
        String contentType,
        long sizeBytes,
        String sha256Hex,
        String storagePath,
        String damageNote,
        String uploadedBy,
        OffsetDateTime uploadedAt
) {
}
