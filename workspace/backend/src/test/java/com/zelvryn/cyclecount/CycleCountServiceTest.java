package com.zelvryn.cyclecount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zelvryn.cyclecount.dto.BatchApproveRequest;
import com.zelvryn.cyclecount.dto.BatchApproveResponse;
import com.zelvryn.cyclecount.dto.BinCountSummaryDto;
import com.zelvryn.cyclecount.dto.UpdateCountRequest;
import com.zelvryn.cyclecount.repository.CycleCountRepository;
import com.zelvryn.cyclecount.repository.DamagePhotoRepository;
import com.zelvryn.cyclecount.service.ConflictException;
import com.zelvryn.cyclecount.service.CycleCountService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CycleCountServiceTest {

    private CycleCountRepository countRepository;
    private DamagePhotoRepository photoRepository;
    private CycleCountService service;

    @BeforeEach
    void setUp() {
        countRepository = mock(CycleCountRepository.class);
        photoRepository = mock(DamagePhotoRepository.class);
        service = new CycleCountService(countRepository, photoRepository);
    }

    @Test
    void batchApproveSeparatesApprovedAndSkippedItems() {
        when(countRepository.approveCountedItems(List.of(3L, 4L, 6L), "supervisor-01"))
                .thenReturn(List.of(3L, 6L));

        BatchApproveResponse response = service.batchApprove(new BatchApproveRequest(List.of(3L, 4L, 6L, 3L), "supervisor-01"));

        assertEquals(List.of(3L, 6L), response.approvedIds());
        assertEquals(List.of(4L), response.skippedIds());
        assertEquals(2, response.updatedCount());
    }

    @Test
    void optimisticUpdateMismatchThrowsConflictWithServerState() {
        BinCountSummaryDto serverItem = new BinCountSummaryDto(
                1L, 1L, "A01-R01-L1", "A", "01", "R01", "L1",
                1L, "SKU-0001", "Hex Bolt M6 Series-10", "FASTENERS", "EA",
                50, 52, 2, "COUNTED", "recount", 2, 0, "clerk-02", OffsetDateTime.now()
        );
        when(countRepository.updateCountOptimistic(1L, 48, "stale", "desktop-clerk", 1)).thenReturn(0);
        when(countRepository.findById(1L)).thenReturn(Optional.of(serverItem));

        ConflictException ex = assertThrows(
                ConflictException.class,
                () -> service.updateCount(1L, new UpdateCountRequest(48, "stale", "desktop-clerk", 1))
        );

        assertEquals(2, ex.toPayload().get("server_version"));
        assertEquals(1, ex.toPayload().get("expected_version"));
    }
}
