package org.sy.delivery.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record MenuCreateRequest(

        @NotBlank @Size(max = 50)
        String name,

        // 1원 이상만 가능
        @NotNull @Positive
        Integer price,

        // 재고 0 가능
        @NotNull @PositiveOrZero
        Integer stock
) {
}
