package org.sy.delivery.auth.jwt;

import org.sy.delivery.user.domain.UserRole;

public record AuthUser (
        Long userId,
        UserRole role
) {
}
