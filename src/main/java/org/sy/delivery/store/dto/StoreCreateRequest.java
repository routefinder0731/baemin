package org.sy.delivery.store.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.sy.delivery.store.domain.StoreCategory;

public record StoreCreateRequest(

        @NotBlank @Size(max = 50)
        String name,

        @NotNull
        StoreCategory category,

        @NotNull @PositiveOrZero
        int minOrderAmount,

        @NotNull @PositiveOrZero
        int deliveryFee
) {
}
