package com.zelvryn.cyclecount.service;

import com.zelvryn.cyclecount.dto.BatchApproveRequest;
import com.zelvryn.cyclecount.dto.BatchApproveResponse;
import com.zelvryn.cyclecount.dto.BinCountSummaryDto;
import com.zelvryn.cyclecount.dto.CountDetailResponse;
import com.zelvryn.cyclecount.dto.CountListResponse;
import com.zelvryn.cyclecount.dto.UpdateCountRequest;
import com.zelvryn.cyclecount.repository.CycleCountRepository;
import com.zelvryn.cyclecount.repository.DamagePhotoRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CycleCountService {

    private static final int MAX_PAGE_SIZE = 200;

    private final CycleCountRepository countRepository;
    private final DamagePhotoRepository photoRepository;

    public CycleCountService(CycleCountRepository countRepository, DamagePhotoRepository photoRepository) {
        this.countRepository = countRepository;
        this.photoRepository = photoRepository;
    }

    public CountListResponse listCounts(String zone, String status, String query, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        List<BinCountSummaryDto> items = countRepository.findAll(zone, status, query, safePage, safeSize);
        long total = countRepository.countAll(zone, status, query);
        return new CountListResponse(items, total, safePage, safeSize, countRepository.fetchSummary());
    }

    public CountDetailResponse getCountDetail(long id) {
        BinCountSummaryDto item = countRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cycle count item not found: " + id));
        return new CountDetailResponse(item, photoRepository.findByCountItemId(id));
    }

    @Transactional
    public BinCountSummaryDto updateCount(long id, UpdateCountRequest request) {
        String notes = request.notes() == null ? "" : request.notes().trim();
        String operator = (request.operatorId() == null || request.operatorId().isBlank())
                ? "desktop-clerk"
                : request.operatorId().trim();

        int updated;
        if (request.expectedVersion() != null) {
            updated = countRepository.updateCountOptimistic(
                    id, request.countedQty(), notes, operator, request.expectedVersion());
            if (updated == 0) {
                BinCountSummaryDto serverItem = countRepository.findById(id)
                        .orElseThrow(() -> new NotFoundException("Cycle count item not found: " + id));
                throw new ConflictException(
                        "Count item version mismatch",
                        null,
                        request.expectedVersion(),
                        serverItem,
                        request.countedQty(),
                        notes
                );
            }
        } else {
            updated = countRepository.updateCountUnconditional(id, request.countedQty(), notes, operator);
            if (updated == 0) {
                throw new NotFoundException("Cycle count item not found: " + id);
            }
        }

        return countRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cycle count item not found: " + id));
    }

    @Transactional
    public BatchApproveResponse batchApprove(BatchApproveRequest request) {
        List<Long> uniqueIds = List.copyOf(new LinkedHashSet<>(request.itemIds()));
        String approver = (request.approverId() == null || request.approverId().isBlank())
                ? "supervisor-01"
                : request.approverId().trim();

        List<Long> approved = countRepository.approveCountedItems(uniqueIds, approver);
        Set<Long> approvedSet = Set.copyOf(approved);
        List<Long> skipped = uniqueIds.stream().filter(id -> !approvedSet.contains(id)).toList();
        return new BatchApproveResponse(approved, skipped, approved.size());
    }
}
