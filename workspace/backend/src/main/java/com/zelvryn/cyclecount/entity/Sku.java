package com.zelvryn.cyclecount.entity;

import java.time.OffsetDateTime;

public record Sku(
        long id,
        String skuCode,
        String skuName,
        String category,
        String uom,
        int unitCostCents,
        OffsetDateTime createdAt
) {
}
