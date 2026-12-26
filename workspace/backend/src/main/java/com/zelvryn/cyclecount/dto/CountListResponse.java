package com.zelvryn.cyclecount.dto;

import java.util.List;

public record CountListResponse(
        List<BinCountSummaryDto> items,
        long total,
        int page,
        int size,
        WarehouseSummaryDto summary
) {
    public record WarehouseSummaryDto(
            long totalBins,
            long totalSkus,
            long totalItems,
            long pendingCount,
            long countedCount,
            long approvedCount
    ) {
    }
}
