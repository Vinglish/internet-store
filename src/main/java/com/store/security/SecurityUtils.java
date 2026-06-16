package com.store.security;

import com.store.entity.UserRole;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static SecurityUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser securityUser) {
            return securityUser;
        }
        throw StoreException.of(StoreErrorCode.INVALID_CREDENTIALS);
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static boolean isAdmin() {
        return currentUser().getRole() == UserRole.ADMIN;
    }

    public static void assertOwnerOrAdmin(Long userId) {
        if (!isAdmin() && !currentUserId().equals(userId)) {
            throw StoreException.of(StoreErrorCode.ACCESS_DENIED);
        }
    }
}
