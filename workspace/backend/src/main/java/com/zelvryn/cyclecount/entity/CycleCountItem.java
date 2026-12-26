package com.zelvryn.cyclecount.entity;

import java.time.OffsetDateTime;

public record CycleCountItem(
        long id,
        long binId,
        long skuId,
        int expectedQty,
        Integer countedQty,
        String status,
        String notes,
        int version,
        String updatedBy,
        OffsetDateTime updatedAt
) {
}
