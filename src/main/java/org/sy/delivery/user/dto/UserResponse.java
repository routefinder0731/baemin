package org.sy.delivery.user.dto;

import org.sy.delivery.user.domain.User;
import org.sy.delivery.user.domain.UserRole;

public record UserResponse(String id, String email, String name, UserRole role) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId().toString(),
                user.getEmail(),
                user.getName(),
                user.getRole()
        );
    }

}
