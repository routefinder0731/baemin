package org.sy.delivery.store.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record DeliveryAreaRequest(
        @NotNull @Size(max = 50)
        Set<@NotBlank @Pattern(regexp = "\\d{10}") String> dongCodes
) {
}
