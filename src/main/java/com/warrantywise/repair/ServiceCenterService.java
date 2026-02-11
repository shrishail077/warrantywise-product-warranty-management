package com.warrantywise.repair;

import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.repair.dto.ServiceCenterCreateRequest;
import com.warrantywise.repair.dto.ServiceCenterResponse;
import com.warrantywise.security.UserAccount;
import com.warrantywise.security.UserAccountRepository;
import com.warrantywise.security.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Manages authorized service center accounts and operational status.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ServiceCenterService {

    private final ServiceCenterRepository serviceCenterRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final ServiceCenterMapper serviceCenterMapper;

    @Transactional
    public ServiceCenterResponse createServiceCenter(ServiceCenterCreateRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        String normalizedEmail = request.email().trim().toLowerCase();

        if (serviceCenterRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new DuplicateResourceException("A service center with code '" + normalizedCode + "' already exists.");
        }
        if (serviceCenterRepository.existsByEmailIgnoreCase(normalizedEmail)
                || userAccountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with email '" + normalizedEmail + "' already exists.");
        }

        UserAccount account = UserAccount.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.name().trim())
                .role(UserRole.SERVICE_CENTER)
                .active(Boolean.TRUE)
                .build();
        UserAccount savedAccount = userAccountRepository.save(account);

        ServiceCenter serviceCenter = ServiceCenter.builder()
                .userAccount(savedAccount)
                .code(normalizedCode)
                .name(request.name().trim())
                .email(normalizedEmail)
                .phone(request.phone().trim())
                .city(request.city().trim())
                .address(request.address().trim())
                .active(Boolean.TRUE)
                .build();

        ServiceCenter savedCenter = serviceCenterRepository.save(serviceCenter);
        log.info("Created service center {} (code={})", savedCenter.getId(), savedCenter.getCode());
        return serviceCenterMapper.toResponse(savedCenter);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ServiceCenterResponse> listServiceCenters(boolean activeOnly, Pageable pageable) {
        Page<ServiceCenter> page = activeOnly
                ? serviceCenterRepository.findByActiveTrue(pageable)
                : serviceCenterRepository.findAll(pageable);
        return PagedResponse.from(page.map(serviceCenterMapper::toResponse));
    }

    @Transactional
    public ServiceCenterResponse setServiceCenterActive(UUID serviceCenterId, boolean active) {
        ServiceCenter center = findWithUserById(serviceCenterId);
        center.setActive(active);
        if (center.getUserAccount() != null) {
            center.getUserAccount().setActive(active);
            userAccountRepository.save(center.getUserAccount());
        }
        ServiceCenter saved = serviceCenterRepository.save(center);
        log.info("Set service center {} active={}", saved.getId(), active);
        return serviceCenterMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ServiceCenter findWithUserById(UUID serviceCenterId) {
        return serviceCenterRepository.findWithUserById(serviceCenterId)
                .orElseThrow(() -> new ResourceNotFoundException("Service center not found with id: " + serviceCenterId));
    }
}
