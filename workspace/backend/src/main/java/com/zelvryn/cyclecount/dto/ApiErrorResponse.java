package com.zelvryn.cyclecount.dto;

import java.util.Map;

public record ApiErrorResponse(
        String error,
        String message,
        Map<String, Object> details
) {
}
