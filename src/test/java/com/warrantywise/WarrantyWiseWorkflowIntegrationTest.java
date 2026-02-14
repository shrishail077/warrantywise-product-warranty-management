package com.warrantywise;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warrantywise.claim.dto.ClaimApproveRequest;
import com.warrantywise.claim.dto.ClaimRejectRequest;
import com.warrantywise.claim.dto.ClaimSubmitRequest;
import com.warrantywise.product.dto.ProductCreateRequest;
import com.warrantywise.registration.dto.ProductRegistrationRequest;
import com.warrantywise.repair.RepairStatus;
import com.warrantywise.repair.dto.AssignClaimRequest;
import com.warrantywise.repair.dto.RepairStatusUpdateRequest;
import com.warrantywise.repair.dto.ServiceCenterCreateRequest;
import com.warrantywise.security.dto.LoginRequest;
import com.warrantywise.security.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.bootstrap.enabled=true",
        "app.bootstrap.admin-email=admin@warrantywise.com",
        "app.bootstrap.admin-password=Admin@12345"
})
class WarrantyWiseWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullWarrantyAndRepairWorkflow_andRoleBasedRestrictions() throws Exception {
        // 0. Unauthenticated access to protected resource returns 401
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());

        // 0b. OpenAPI docs endpoint is publicly accessible
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("WarrantyWise API"));

        // 1. Admin logs in using bootstrapped dev credentials
        String adminToken = loginAndExtractToken("admin@warrantywise.com", "Admin@12345");

        // 2. Admin creates a product with 24-month warranty duration
        MvcResult productResult = mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductCreateRequest(
                                "WW-INT-01",
                                "AeroBook 14",
                                "Laptops",
                                "ApexTech",
                                "Ultrabook laptop",
                                24
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.warrantyDurationMonths").value(24))
                .andReturn();
        UUID productId = extractUuid(productResult, "data.id");

        // 3. Customer 1 registers & logs in; Customer 2 also registers
        String customer1Token = registerCustomerAndExtractToken(
                "Aarav Mehta", "aarav.int@example.com", "Customer@123", "+91-9900112233", "Bengaluru"
        );
        String customer2Token = registerCustomerAndExtractToken(
                "Neha Kapoor", "neha.int@example.com", "Customer@123", "+91-9900112244", "Mumbai"
        );

        // Role restriction: customer cannot access admin endpoint
        mockMvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductCreateRequest(
                                "WW-BLOCK", "Blocked", "Cat", "Brand", null, 12
                        ))))
                .andExpect(status().isForbidden());

        // 4. Customer 1 registers product with serial number and purchase date
        LocalDate purchaseDate = LocalDate.now().minusMonths(2);
        MvcResult registrationResult = mockMvc.perform(post("/api/registrations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductRegistrationRequest(
                                productId,
                                "SN-INT-2026-001",
                                purchaseDate,
                                "INV-771"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.warrantyExpiryDate").value(purchaseDate.plusMonths(24).toString()))
                .andExpect(jsonPath("$.data.underWarranty").value(true))
                .andReturn();
        UUID registrationId = extractUuid(registrationResult, "data.id");

        // Duplicate serial number registration fails with 409 Conflict
        mockMvc.perform(post("/api/registrations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer2Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductRegistrationRequest(
                                productId,
                                "SN-INT-2026-001",
                                purchaseDate,
                                null
                        ))))
                .andExpect(status().isConflict());

        // 5. Warranty status check works for owner and rejects another customer
        mockMvc.perform(get("/api/warranty/check")
                        .param("serialNumber", "SN-INT-2026-001")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.underWarranty").value(true));

        mockMvc.perform(get("/api/warranty/check")
                        .param("serialNumber", "SN-INT-2026-001")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer2Token)))
                .andExpect(status().isForbidden());

        // 6. Customer 2 cannot submit a claim for Customer 1's registration
        mockMvc.perform(post("/api/claims")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer2Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClaimSubmitRequest(
                                registrationId,
                                "Unauthorized claim attempt on someone else's laptop"
                        ))))
                .andExpect(status().isForbidden());

        // 7. Customer 1 submits a valid repair claim
        MvcResult claimResult = mockMvc.perform(post("/api/claims")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClaimSubmitRequest(
                                registrationId,
                                "Laptop USB-C charging port fails intermittently during charging"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andReturn();
        UUID claimId = extractUuid(claimResult, "data.id");

        // Duplicate open claim on the same registration is rejected
        mockMvc.perform(post("/api/claims")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClaimSubmitRequest(
                                registrationId,
                                "Trying to submit another open claim while first is active"
                        ))))
                .andExpect(status().isConflict());

        // 8. Admin approves the claim
        mockMvc.perform(post("/api/admin/claims/{claimId}/approve", claimId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClaimApproveRequest("Approved for repair"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // Rejecting an already approved claim violates lifecycle transition
        mockMvc.perform(post("/api/admin/claims/{claimId}/reject", claimId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClaimRejectRequest("Invalid transition", null))))
                .andExpect(status().isConflict());

        // 9. Admin creates two service centers and assigns the approved claim to Center 1
        MvcResult center1Result = mockMvc.perform(post("/api/admin/service-centers")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ServiceCenterCreateRequest(
                                "SC-INT-01",
                                "Indiranagar Repair Hub",
                                "sc1.int@warrantywise.com",
                                "Service@123",
                                "+91-80-40009999",
                                "Bengaluru",
                                "100 Feet Road, Indiranagar"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID serviceCenter1Id = extractUuid(center1Result, "data.id");

        mockMvc.perform(post("/api/admin/service-centers")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ServiceCenterCreateRequest(
                                "SC-INT-02",
                                "Koramangala Repair Hub",
                                "sc2.int@warrantywise.com",
                                "Service@123",
                                "+91-80-40008888",
                                "Bengaluru",
                                "80 Feet Road, Koramangala"
                        ))))
                .andExpect(status().isCreated());

        MvcResult assignmentResult = mockMvc.perform(post("/api/admin/claims/{claimId}/assign", claimId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignClaimRequest(
                                serviceCenter1Id,
                                "Assigning for USB-C daughterboard inspection"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.data.claimStatus").value("ASSIGNED"))
                .andReturn();
        UUID assignmentId = extractUuid(assignmentResult, "data.id");

        // 10. Service Center 2 cannot update or view Service Center 1's repair
        String sc1Token = loginAndExtractToken("sc1.int@warrantywise.com", "Service@123");
        String sc2Token = loginAndExtractToken("sc2.int@warrantywise.com", "Service@123");

        mockMvc.perform(patch("/api/service-center/repairs/{assignmentId}/status", assignmentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sc2Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RepairStatusUpdateRequest(
                                RepairStatus.IN_REPAIR, "Unauthorized update"
                        ))))
                .andExpect(status().isForbidden());

        // Service Center 1 updates progress: IN_REPAIR -> REPAIRED -> CLOSED
        mockMvc.perform(patch("/api/service-center/repairs/{assignmentId}/status", assignmentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sc1Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RepairStatusUpdateRequest(
                                RepairStatus.IN_REPAIR, "Replacing faulty USB-C controller"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_REPAIR"));

        mockMvc.perform(patch("/api/service-center/repairs/{assignmentId}/status", assignmentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sc1Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RepairStatusUpdateRequest(
                                RepairStatus.REPAIRED, "Charging port tested at 65W"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REPAIRED"));

        mockMvc.perform(patch("/api/service-center/repairs/{assignmentId}/status", assignmentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sc1Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RepairStatusUpdateRequest(
                                RepairStatus.CLOSED, "Device returned to customer"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.claimStatus").value("CLOSED"));

        // 11. Customer 1 tracks claim status and verifies complete chronological history
        MvcResult historyResult = mockMvc.perform(get("/api/claims/{claimId}/history", claimId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(6))
                .andReturn();

        JsonNode historyArray = objectMapper.readTree(historyResult.getResponse().getContentAsString()).get("data");
        assertThat(historyArray.get(0).get("newStatus").asText()).isEqualTo("SUBMITTED");
        assertThat(historyArray.get(1).get("newStatus").asText()).isEqualTo("APPROVED");
        assertThat(historyArray.get(2).get("newStatus").asText()).isEqualTo("ASSIGNED");
        assertThat(historyArray.get(3).get("newStatus").asText()).isEqualTo("IN_REPAIR");
        assertThat(historyArray.get(4).get("newStatus").asText()).isEqualTo("REPAIRED");
        assertThat(historyArray.get(5).get("newStatus").asText()).isEqualTo("CLOSED");

        // Customer 1 also received notifications for the lifecycle updates
        mockMvc.perform(get("/api/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(6));
    }

    private String loginAndExtractToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }

    private String registerCustomerAndExtractToken(
            String fullName, String email, String password, String phone, String address
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(
                                fullName, email, password, phone, address
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }

    private UUID extractUuid(MvcResult result, String dotPath) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        for (String part : dotPath.split("\\.")) {
            node = node.path(part);
        }
        return UUID.fromString(node.asText());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
