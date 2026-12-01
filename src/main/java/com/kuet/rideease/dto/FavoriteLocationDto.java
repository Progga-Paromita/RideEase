package com.kuet.rideease.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class FavoriteLocationDto {
    private Long id;
    private Long userId;
    private Long placeId;
    private String placeName;
    private String placeArea;
    private String label;
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotNull(message = "Please choose a place to save.")
        private Long placeId;

        @NotBlank(message = "Please give this favorite place a label.")
        @Size(max = 80, message = "Label must be at most 80 characters.")
        private String label;
    }
}
