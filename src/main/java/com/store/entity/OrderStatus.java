package com.store.entity;

/**
 * Order status. {@link jakarta.persistence.EnumType#STRING} stores the enum name in the database.
 */
public enum OrderStatus {
    CREATED,
    PAID,
    CANCELLED
}
