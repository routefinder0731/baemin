package org.sy.baemin.auth.jwt;

import org.sy.baemin.user.domain.UserRole;

public record AuthUser (
        Long userId,
        UserRole role
) {
}
