package com.warrantywise.repair;

import com.warrantywise.common.dto.ApiResponse;
import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.repair.dto.AssignClaimRequest;
import com.warrantywise.repair.dto.RepairAssignmentResponse;
import com.warrantywise.repair.dto.ServiceCenterCreateRequest;
import com.warrantywise.repair.dto.ServiceCenterResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Administrative endpoints for managing service centers and assigning approved claims.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin - Service Centers & Assignment", description = "Create service centers and assign approved claims")
public class AdminServiceCenterController {

    private final ServiceCenterService serviceCenterService;
    private final RepairAssignmentService repairAssignmentService;

    @PostMapping("/service-centers")
    @Operation(summary = "Create an authorized service center with its login account")
    public ResponseEntity<ApiResponse<ServiceCenterResponse>> createServiceCenter(
            @Valid @RequestBody ServiceCenterCreateRequest request
    ) {
        ServiceCenterResponse created = serviceCenterService.createServiceCenter(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Service center created successfully", created));
    }

    @GetMapping("/service-centers")
    @Operation(summary = "List service centers")
    public ResponseEntity<ApiResponse<PagedResponse<ServiceCenterResponse>>> listServiceCenters(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @ParameterObject @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(serviceCenterService.listServiceCenters(activeOnly, pageable)));
    }

    @PatchMapping("/service-centers/{serviceCenterId}/activate")
    @Operation(summary = "Activate a service center and its login account")
    public ResponseEntity<ApiResponse<ServiceCenterResponse>> activateServiceCenter(@PathVariable UUID serviceCenterId) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Service center activated",
                serviceCenterService.setServiceCenterActive(serviceCenterId, true)
        ));
    }

    @PatchMapping("/service-centers/{serviceCenterId}/deactivate")
    @Operation(summary = "Deactivate a service center and its login account")
    public ResponseEntity<ApiResponse<ServiceCenterResponse>> deactivateServiceCenter(@PathVariable UUID serviceCenterId) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Service center deactivated",
                serviceCenterService.setServiceCenterActive(serviceCenterId, false)
        ));
    }

    @PostMapping("/claims/{claimId}/assign")
    @Operation(summary = "Assign an approved warranty claim to an active service center")
    public ResponseEntity<ApiResponse<RepairAssignmentResponse>> assignClaim(
            @PathVariable UUID claimId,
            @Valid @RequestBody AssignClaimRequest request
    ) {
        RepairAssignmentResponse assignment = repairAssignmentService.assignClaim(claimId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Claim assigned to service center", assignment));
    }
}
