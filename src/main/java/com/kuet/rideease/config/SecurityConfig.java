package com.kuet.rideease.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kuet.rideease.dto.ApiErrorResponse;
import com.kuet.rideease.entity.ApprovalStatus;
import com.kuet.rideease.entity.DriverProfile;
import com.kuet.rideease.entity.RoleName;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.repository.DriverProfileRepository;
import com.kuet.rideease.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;

import java.time.Instant;
import java.util.Optional;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserRepository userRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final DriverApprovalFilter driverApprovalFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/register", "/register/driver",
                                "/css/**", "/js/**", "/favicon.ico", "/favicon.svg",
                                "/actuator/health", "/actuator/prometheus",
                                "/error", "/access-denied").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/passengers", "/api/drivers").permitAll()
                        .requestMatchers("/passenger/**").hasRole("PASSENGER")
                        .requestMatchers("/driver/**").hasRole("DRIVER")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/users/*/account-status").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/users/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/places").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/places/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/places/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/pricing-settings").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/statistics").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/drivers").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/drivers/*/approval").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/rides/*").hasRole("ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(authenticationSuccessHandler())
                        .failureHandler(authenticationFailureHandler())
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler())
                )
                .addFilterAfter(driverApprovalFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            Optional<User> userOpt = userRepository.findByEmailIgnoreCase(authentication.getName());
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                String requestedType = request.getParameter("loginType");
                if (requestedType != null && !requestedType.isBlank()) {
                    String normalized = requestedType.trim().toLowerCase();
                    boolean matches = switch (normalized) {
                        case "passenger" -> user.hasRole(RoleName.ROLE_PASSENGER);
                        case "driver" -> user.hasRole(RoleName.ROLE_DRIVER);
                        case "admin" -> user.hasRole(RoleName.ROLE_ADMIN);
                        default -> false;
                    };
                    if (!matches) {
                        new SecurityContextLogoutHandler().logout(request, response, authentication);
                        String safeType = ("driver".equals(normalized) || "admin".equals(normalized)) ? normalized : "passenger";
                        response.sendRedirect("/login?type=" + safeType + "&wrongType=" + safeType);
                        return;
                    }
                }
                if (user.hasRole(RoleName.ROLE_ADMIN)) {
                    response.sendRedirect("/admin/dashboard");
                    return;
                }
                if (user.hasRole(RoleName.ROLE_DRIVER)) {
                    Optional<DriverProfile> dp = driverProfileRepository.findByUserId(user.getId());
                    if (dp.isPresent() && dp.get().getApprovalStatus() == ApprovalStatus.APPROVED) {
                        response.sendRedirect("/driver/home");
                    } else {
                        response.sendRedirect("/driver/pending");
                    }
                    return;
                }
                if (user.hasRole(RoleName.ROLE_PASSENGER)) {
                    response.sendRedirect("/passenger/home");
                    return;
                }
            }
            response.sendRedirect("/");
        };
    }

    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return (request, response, exception) -> {
            if (exception instanceof DisabledException
                    || (exception.getCause() instanceof DisabledException)) {
                response.sendRedirect("/login?paused=true");
            } else {
                response.sendRedirect("/login?error=true");
            }
        };
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> {
            if (request.getRequestURI().startsWith("/api/")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                ApiErrorResponse err = ApiErrorResponse.builder()
                        .timestamp(Instant.now())
                        .status(HttpStatus.UNAUTHORIZED.value())
                        .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                        .message("Please sign in to continue.")
                        .path(request.getRequestURI())
                        .build();
                objectMapper.writeValue(response.getOutputStream(), err);
            } else {
                response.sendRedirect("/login");
            }
        };
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            if (request.getRequestURI().startsWith("/api/")) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                ApiErrorResponse err = ApiErrorResponse.builder()
                        .timestamp(Instant.now())
                        .status(HttpStatus.FORBIDDEN.value())
                        .error(HttpStatus.FORBIDDEN.getReasonPhrase())
                        .message("You don't have access to this action.")
                        .path(request.getRequestURI())
                        .build();
                objectMapper.writeValue(response.getOutputStream(), err);
            } else {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                request.getRequestDispatcher("/access-denied").forward(request, response);
            }
        };
    }
}
