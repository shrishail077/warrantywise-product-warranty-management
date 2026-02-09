package com.warrantywise.registration;

import com.warrantywise.common.dto.ApiResponse;
import com.warrantywise.registration.dto.WarrantyStatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Endpoints for verifying product warranty eligibility and remaining coverage.
 */
@RestController
@RequestMapping("/api/warranty")
@RequiredArgsConstructor
@Tag(name = "Warranty Status", description = "Check warranty validity and remaining days")
public class WarrantyController {

    private final ProductRegistrationService registrationService;

    @GetMapping("/check")
    @Operation(summary = "Check warranty status by serial number")
    public ResponseEntity<ApiResponse<WarrantyStatusResponse>> checkBySerialNumber(@RequestParam String serialNumber) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.checkWarrantyBySerialNumber(serialNumber)));
    }

    @GetMapping("/registrations/{registrationId}")
    @Operation(summary = "Check warranty status by registration ID")
    public ResponseEntity<ApiResponse<WarrantyStatusResponse>> checkByRegistrationId(@PathVariable UUID registrationId) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.checkWarrantyByRegistrationId(registrationId)));
    }
}
