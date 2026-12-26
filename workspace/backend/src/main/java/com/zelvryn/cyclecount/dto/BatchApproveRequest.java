package com.zelvryn.cyclecount.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BatchApproveRequest(
        @NotEmpty List<Long> itemIds,
        @Size(max = 64) String approverId
) {
}
