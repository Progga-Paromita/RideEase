package com.kuet.rideease.dto;

import com.kuet.rideease.entity.ComplaintStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplaintDto {
    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private Long rideId;
    private String subject;
    private String message;
    private String adminReply;
    private ComplaintStatus status;
    private String statusText;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        private Long rideId;

        @NotBlank(message = "Please enter a short subject.")
        @Size(max = 200, message = "Subject must be at most 200 characters.")
        private String subject;

        @NotBlank(message = "Please describe how we can help.")
        @Size(max = 2000, message = "Message must be at most 2000 characters.")
        private String message;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        @Size(max = 2000, message = "Reply must be at most 2000 characters.")
        private String adminReply;

        private ComplaintStatus status;
    }
}
