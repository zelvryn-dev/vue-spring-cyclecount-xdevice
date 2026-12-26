package com.zelvryn.cyclecount.dto;

import java.util.List;

public record BatchApproveResponse(
        List<Long> approvedIds,
        List<Long> skippedIds,
        int updatedCount
) {
}
