package org.sy.delivery.menu.dto;

import jakarta.validation.constraints.NotNull;
import org.sy.delivery.menu.domain.MenuStatus;

public record MenuStatusRequest(

        @NotNull
        MenuStatus status
) {
}
