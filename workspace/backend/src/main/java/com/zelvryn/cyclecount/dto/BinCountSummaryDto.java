package com.zelvryn.cyclecount.dto;

import java.time.OffsetDateTime;

public record BinCountSummaryDto(
        long id,
        long binId,
        String binCode,
        String zone,
        String aisle,
        String rack,
        String level,
        long skuId,
        String skuCode,
        String skuName,
        String category,
        String uom,
        int expectedQty,
        Integer countedQty,
        Integer varianceQty,
        String status,
        String notes,
        int version,
        int photoCount,
        String updatedBy,
        OffsetDateTime updatedAt
) {
}
