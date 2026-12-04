package com.kuet.rideease.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class RatingDto {
    private Long id;
    private Long rideId;
    private Long passengerId;
    private String passengerName;
    private Long driverId;
    private Integer stars;
    private String comment;
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotNull(message = "Please choose a star rating from 1 to 5.")
        @Min(value = 1, message = "Rating must be at least 1 star.")
        @Max(value = 5, message = "Rating cannot be more than 5 stars.")
        private Integer stars;

        @Size(max = 1000, message = "Comment must be at most 1000 characters.")
        private String comment;
    }
}
