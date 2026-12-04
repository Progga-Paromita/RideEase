package com.kuet.rideease.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlaceDto {
    private Long id;
    private String name;
    private String area;
    private Double latitude;
    private Double longitude;
    private boolean active;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotBlank(message = "Please enter a place name.")
        @Size(max = 120, message = "Place name is too long.")
        private String name;

        @Size(max = 120, message = "Area name is too long.")
        private String area;

        @NotNull(message = "Please enter the latitude.")
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90.")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90.")
        private Double latitude;

        @NotNull(message = "Please enter the longitude.")
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180.")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180.")
        private Double longitude;

        private Boolean active;
    }
}
