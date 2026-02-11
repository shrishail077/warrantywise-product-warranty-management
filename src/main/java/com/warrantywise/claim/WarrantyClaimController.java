package com.warrantywise.claim;

import com.warrantywise.claim.dto.ClaimHistoryResponse;
import com.warrantywise.claim.dto.ClaimResponse;
import com.warrantywise.claim.dto.ClaimSubmitRequest;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Endpoints for submitting, viewing, and tracking warranty repair claims.
 */
@RestController
@RequestMapping("/api/claims")
@RequiredArgsConstructor
@Tag(name = "Warranty Claims", description = "Submit warranty claims and track status history")
public class WarrantyClaimController {

    private final WarrantyClaimService claimService;

    @PostMapping
    @Operation(summary = "Submit a new warranty repair claim for a registered product")
    public ResponseEntity<ApiResponse<ClaimResponse>> submitClaim(@Valid @RequestBody ClaimSubmitRequest request) {
        ClaimResponse created = claimService.submitClaim(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Warranty claim submitted successfully", created));
    }

    @GetMapping
    @Operation(summary = "List warranty claims (customer sees own claims, admin sees all)")
    public ResponseEntity<ApiResponse<PagedResponse<ClaimResponse>>> listClaims(
            @RequestParam(required = false) ClaimStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "submittedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.listClaimsForCurrentUser(status, pageable)));
    }

    @GetMapping("/{claimId}")
    @Operation(summary = "Get warranty claim details and complete audit history")
    public ResponseEntity<ApiResponse<ClaimResponse>> getClaim(@PathVariable UUID claimId) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.getClaim(claimId)));
    }

    @GetMapping("/{claimId}/history")
    @Operation(summary = "View chronological status history of a warranty claim")
    public ResponseEntity<ApiResponse<List<ClaimHistoryResponse>>> getClaimHistory(@PathVariable UUID claimId) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.getClaimHistory(claimId)));
    }
}
