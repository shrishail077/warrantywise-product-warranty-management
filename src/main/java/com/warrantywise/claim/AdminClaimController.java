package com.warrantywise.claim;

import com.warrantywise.claim.dto.ClaimApproveRequest;
import com.warrantywise.claim.dto.ClaimRejectRequest;
import com.warrantywise.claim.dto.ClaimResponse;
import com.warrantywise.common.dto.ApiResponse;
import com.warrantywise.common.dto.PagedResponse;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Administrative endpoints for reviewing, approving, and rejecting warranty claims.
 */
@RestController
@RequestMapping("/api/admin/claims")
@RequiredArgsConstructor
@Tag(name = "Admin - Claims", description = "Review, approve, and reject customer warranty claims")
public class AdminClaimController {

    private final WarrantyClaimService claimService;

    @GetMapping
    @Operation(summary = "List all warranty claims with optional status filter")
    public ResponseEntity<ApiResponse<PagedResponse<ClaimResponse>>> listAllClaims(
            @RequestParam(required = false) ClaimStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "submittedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.listClaimsForCurrentUser(status, pageable)));
    }

    @PostMapping("/{claimId}/approve")
    @Operation(summary = "Approve a submitted warranty claim")
    public ResponseEntity<ApiResponse<ClaimResponse>> approveClaim(
            @PathVariable UUID claimId,
            @Valid @RequestBody(required = false) ClaimApproveRequest request
    ) {
        ClaimResponse approved = claimService.approveClaim(claimId, request);
        return ResponseEntity.ok(ApiResponse.ok("Warranty claim approved", approved));
    }

    @PostMapping("/{claimId}/reject")
    @Operation(summary = "Reject a submitted warranty claim")
    public ResponseEntity<ApiResponse<ClaimResponse>> rejectClaim(
            @PathVariable UUID claimId,
            @Valid @RequestBody ClaimRejectRequest request
    ) {
        ClaimResponse rejected = claimService.rejectClaim(claimId, request);
        return ResponseEntity.ok(ApiResponse.ok("Warranty claim rejected", rejected));
    }
}
