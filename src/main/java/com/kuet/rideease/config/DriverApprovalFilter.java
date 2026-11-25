package com.kuet.rideease.config;

import com.kuet.rideease.entity.ApprovalStatus;
import com.kuet.rideease.entity.DriverProfile;
import com.kuet.rideease.entity.RoleName;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.repository.DriverProfileRepository;
import com.kuet.rideease.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DriverApprovalFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;
    private final DriverProfileRepository driverProfileRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/driver/") && !path.equals("/driver/pending")) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                Optional<User> userOpt = userRepository.findByEmailIgnoreCase(auth.getName());
                if (userOpt.isPresent() && userOpt.get().hasRole(RoleName.ROLE_DRIVER)
                        && !userOpt.get().hasRole(RoleName.ROLE_ADMIN)) {
                    Optional<DriverProfile> profileOpt = driverProfileRepository.findByUserId(userOpt.get().getId());
                    if (profileOpt.isEmpty() || profileOpt.get().getApprovalStatus() != ApprovalStatus.APPROVED) {
                        response.sendRedirect("/driver/pending");
                        return;
                    }
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
