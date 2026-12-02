package org.sy.baemin.store.dto;

import jakarta.validation.constraints.NotNull;
import org.sy.baemin.store.domain.StoreStatus;

public record StoreStatusRequest(
        @NotNull StoreStatus status
) {
}
