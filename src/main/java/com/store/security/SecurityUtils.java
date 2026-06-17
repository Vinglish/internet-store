package com.store.security;

import com.store.entity.Role;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;

import java.util.List;
import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<SecurityUser> optionalCurrentUser() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser securityUser) {
            return Optional.of(securityUser);
        }
        return Optional.empty();
    }

    public static SecurityUser currentUser() {
        return optionalCurrentUser()
                .orElseThrow(() -> StoreException.of(StoreErrorCode.INVALID_CREDENTIALS));
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static boolean hasRole(Role role) {
        return optionalCurrentUser()
                .map(user -> user.getRoles().contains(role))
                .orElse(false);
    }

    public static boolean isAdmin() {
        return hasRole(Role.ADMIN);
    }

    public static void assertOwnerOrAdmin(Long userId) {
        if (!isAdmin() && !currentUserId().equals(userId)) {
            throw StoreException.of(StoreErrorCode.ACCESS_DENIED);
        }
    }
}
