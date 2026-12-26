package com.zelvryn.cyclecount.entity;

import java.time.OffsetDateTime;

public record WarehouseBin(
        long id,
        String binCode,
        String zone,
        String aisle,
        String rack,
        String level,
        String binStatus,
        OffsetDateTime createdAt
) {
}
