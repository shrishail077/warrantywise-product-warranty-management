package com.warrantywise.security;

import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.common.exception.UnauthorizedActionException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Resolves the currently authenticated user principal and backing {@link UserAccount}.
 */
@Component
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserAccountRepository userAccountRepository;

    public UserPrincipal getCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedActionException("No authenticated user found in security context.");
        }
        return principal;
    }

    public UserAccount getCurrentUserAccount() {
        UserPrincipal principal = getCurrentPrincipal();
        return userAccountRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user account not found."));
    }
}
