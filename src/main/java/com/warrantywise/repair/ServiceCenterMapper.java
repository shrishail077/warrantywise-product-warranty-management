package com.warrantywise.repair;

import com.warrantywise.repair.dto.ServiceCenterResponse;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Maps {@link ServiceCenter} entities to API response DTOs.
 */
@Component
public class ServiceCenterMapper {

    public ServiceCenterResponse toResponse(ServiceCenter serviceCenter) {
        UUID userId = serviceCenter.getUserAccount() != null ? serviceCenter.getUserAccount().getId() : null;
        return new ServiceCenterResponse(
                serviceCenter.getId(),
                userId,
                serviceCenter.getCode(),
                serviceCenter.getName(),
                serviceCenter.getEmail(),
                serviceCenter.getPhone(),
                serviceCenter.getCity(),
                serviceCenter.getAddress(),
                Boolean.TRUE.equals(serviceCenter.getActive()),
                serviceCenter.getCreatedAt(),
                serviceCenter.getUpdatedAt()
        );
    }
}
