package com.warrantywise.repair;

import com.warrantywise.common.dto.ApiResponse;
import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.repair.dto.RepairAssignmentResponse;
import com.warrantywise.repair.dto.RepairStatusUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Service center endpoints for viewing assigned repairs and updating progress.
 */
@RestController
@RequestMapping("/api/service-center/repairs")
@RequiredArgsConstructor
@Tag(name = "Service Center - Repairs", description = "View assigned claims and update repair progress")
public class ServiceCenterRepairController {

    private final RepairAssignmentService repairAssignmentService;

    @GetMapping
    @Operation(summary = "List repairs assigned to the authenticated service center")
    public ResponseEntity<ApiResponse<PagedResponse<RepairAssignmentResponse>>> listAssignedRepairs(
            @RequestParam(required = false) RepairStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "assignedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(repairAssignmentService.listMyAssignedRepairs(status, pageable)));
    }

    @GetMapping("/{assignmentId}")
    @Operation(summary = "Get details of an assigned repair")
    public ResponseEntity<ApiResponse<RepairAssignmentResponse>> getAssignedRepair(@PathVariable UUID assignmentId) {
        return ResponseEntity.ok(ApiResponse.ok(repairAssignmentService.getMyAssignedRepair(assignmentId)));
    }

    @PatchMapping("/{assignmentId}/status")
    @Operation(summary = "Update repair status along the lifecycle (IN_REPAIR -> REPAIRED -> CLOSED)")
    public ResponseEntity<ApiResponse<RepairAssignmentResponse>> updateRepairStatus(
            @PathVariable UUID assignmentId,
            @Valid @RequestBody RepairStatusUpdateRequest request
    ) {
        RepairAssignmentResponse updated = repairAssignmentService.updateRepairStatus(assignmentId, request);
        return ResponseEntity.ok(ApiResponse.ok("Repair status updated successfully", updated));
    }
}
