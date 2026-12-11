package org.sy.delivery.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrderCreateRequest(
        @NotBlank @Size(max = 255) String address,
        @NotBlank @Pattern(regexp = "\\d{10}") String dongCode
) {
}
