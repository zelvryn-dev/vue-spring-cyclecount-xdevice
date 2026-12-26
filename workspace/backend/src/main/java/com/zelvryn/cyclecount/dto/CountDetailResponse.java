package com.zelvryn.cyclecount.dto;

import java.util.List;

public record CountDetailResponse(
        BinCountSummaryDto item,
        List<DamagePhotoResponse> photos
) {
}
