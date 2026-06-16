package com.store.exception;

import org.springframework.http.HttpStatus;

public enum StoreErrorCode {

    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "User not found: %s"),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "Product not found: %s"),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "Order not found: %s"),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Comment not found: %s"),
    CART_NOT_FOUND(HttpStatus.NOT_FOUND, "Cart not found for user: %s"),
    WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "Wallet not found for user: %s"),
    PRODUCT_NOT_IN_CART(HttpStatus.NOT_FOUND, "Product not in cart: %s"),

    USER_EMAIL_EXISTS(HttpStatus.CONFLICT, "User with this email already exists: %s"),
    COMMENT_ALREADY_LIKED(HttpStatus.CONFLICT, "You have already liked this comment"),

    INVALID_QUANTITY(HttpStatus.BAD_REQUEST, "Quantity must be greater than zero"),
    INVALID_TOP_UP(HttpStatus.BAD_REQUEST, "Top-up amount must be positive"),
    CART_EMPTY(HttpStatus.BAD_REQUEST, "Cart is empty"),
    INSUFFICIENT_STOCK(HttpStatus.BAD_REQUEST, "Insufficient stock for: %s"),
    INSUFFICIENT_BALANCE(HttpStatus.BAD_REQUEST, "Insufficient wallet balance. Required: %s, available: %s"),

    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid email or password"),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "Access denied");

    private final HttpStatus status;
    private final String message;

    StoreErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
