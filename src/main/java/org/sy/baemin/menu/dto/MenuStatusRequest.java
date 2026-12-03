package org.sy.baemin.menu.dto;

import jakarta.validation.constraints.NotNull;
import org.sy.baemin.menu.domain.MenuStatus;

public record MenuStatusRequest(

        @NotNull
        MenuStatus status
) {
}
