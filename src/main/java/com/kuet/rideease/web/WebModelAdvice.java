package com.kuet.rideease.web;

import com.kuet.rideease.entity.User;
import com.kuet.rideease.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "com.kuet.rideease.web")
@RequiredArgsConstructor
public class WebModelAdvice {

    private final UserRepository userRepository;

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request != null ? request.getRequestURI() : "/";
    }

    @ModelAttribute("currentUserInitials")
    public String currentUserInitials() {
        User user = resolveUser();
        if (user == null || user.getName() == null || user.getName().isBlank()) {
            return "U";
        }
        String[] parts = user.getName().trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    @ModelAttribute("currentUserName")
    public String currentUserName() {
        User user = resolveUser();
        return user != null ? user.getName() : null;
    }

    private User resolveUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userRepository.findByEmailIgnoreCase(auth.getName()).orElse(null);
    }
}
