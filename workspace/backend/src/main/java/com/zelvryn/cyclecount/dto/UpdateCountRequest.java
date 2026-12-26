package com.zelvryn.cyclecount.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateCountRequest(
        @NotNull @Min(0) Integer countedQty,
        @Size(max = 500) String notes,
        @Size(max = 64) String operatorId,
        Integer expectedVersion
) {
}
