package com.kuet.rideease.service;

import com.kuet.rideease.entity.RoleName;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.exception.ResourceNotFoundException;
import com.kuet.rideease.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthHelperService {

    private final UserRepository userRepository;

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new AccessDeniedException("Please sign in to continue.");
        }
        String email = auth.getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    public void requireSelfOrAdmin(Long targetUserId) {
        User current = getCurrentUser();
        if (!current.hasRole(RoleName.ROLE_ADMIN) && !current.getId().equals(targetUserId)) {
            throw new AccessDeniedException("You don't have access to this page.");
        }
    }
}
