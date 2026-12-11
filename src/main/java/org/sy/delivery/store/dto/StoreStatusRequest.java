package org.sy.delivery.store.dto;

import jakarta.validation.constraints.NotNull;
import org.sy.delivery.store.domain.StoreStatus;

public record StoreStatusRequest(
        @NotNull StoreStatus status
) {
}
