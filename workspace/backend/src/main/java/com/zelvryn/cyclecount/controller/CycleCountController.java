package com.zelvryn.cyclecount.controller;

import com.zelvryn.cyclecount.dto.BatchApproveRequest;
import com.zelvryn.cyclecount.dto.BatchApproveResponse;
import com.zelvryn.cyclecount.dto.BinCountSummaryDto;
import com.zelvryn.cyclecount.dto.CountDetailResponse;
import com.zelvryn.cyclecount.dto.CountListResponse;
import com.zelvryn.cyclecount.dto.UpdateCountRequest;
import com.zelvryn.cyclecount.service.CycleCountService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/counts")
public class CycleCountController {

    private final CycleCountService cycleCountService;

    public CycleCountController(CycleCountService cycleCountService) {
        this.cycleCountService = cycleCountService;
    }

    @GetMapping
    public CountListResponse listCounts(
            @RequestParam(required = false) String zone,
            @RequestParam(required = false) String status,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return cycleCountService.listCounts(zone, status, query, page, size);
    }

    @GetMapping("/{id}")
    public CountDetailResponse getCountDetail(@PathVariable long id) {
        return cycleCountService.getCountDetail(id);
    }

    @PutMapping("/{id}")
    public BinCountSummaryDto updateCount(
            @PathVariable long id,
            @Valid @RequestBody UpdateCountRequest request
    ) {
        return cycleCountService.updateCount(id, request);
    }

    @PostMapping("/batch-approve")
    public BatchApproveResponse batchApprove(@Valid @RequestBody BatchApproveRequest request) {
        return cycleCountService.batchApprove(request);
    }
}
