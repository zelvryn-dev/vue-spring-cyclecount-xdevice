package com.zelvryn.cyclecount.service;

import com.zelvryn.cyclecount.dto.BinCountSummaryDto;
import java.util.LinkedHashMap;
import java.util.Map;

public class ConflictException extends RuntimeException {

    private final String clientOpId;
    private final int expectedVersion;
    private final BinCountSummaryDto serverItem;
    private final Integer submittedQty;
    private final String submittedNotes;

    public ConflictException(
            String message,
            String clientOpId,
            int expectedVersion,
            BinCountSummaryDto serverItem,
            Integer submittedQty,
            String submittedNotes
    ) {
        super(message);
        this.clientOpId = clientOpId;
        this.expectedVersion = expectedVersion;
        this.serverItem = serverItem;
        this.submittedQty = submittedQty;
        this.submittedNotes = submittedNotes;
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "VERSION_CONFLICT");
        body.put("message", getMessage());
        if (clientOpId != null) {
            body.put("client_op_id", clientOpId);
        }
        body.put("expected_version", expectedVersion);
        body.put("server_version", serverItem.version());
        body.put("server_item", serverItem);
        Map<String, Object> submitted = new LinkedHashMap<>();
        submitted.put("counted_qty", submittedQty);
        submitted.put("notes", submittedNotes == null ? "" : submittedNotes);
        body.put("submitted", submitted);
        return body;
    }
}
