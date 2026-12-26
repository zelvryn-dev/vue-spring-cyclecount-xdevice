package com.zelvryn.cyclecount.dto;

import java.time.OffsetDateTime;

public record DamagePhotoResponse(
        long id,
        long countItemId,
        String fileName,
        String contentType,
        long sizeBytes,
        String sha256Hex,
        String damageNote,
        String uploadedBy,
        OffsetDateTime uploadedAt
) {
}
