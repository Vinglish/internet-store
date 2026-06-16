package com.store.controller;

import com.store.security.SecurityUtils;
import com.store.service.CartService;
import com.store.dto.CartItemRequest;
import com.store.dto.CartResponse;
import com.store.dto.OrderResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/{userId}/cart")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse get(@PathVariable Long userId) {
        SecurityUtils.assertOwnerOrAdmin(userId);
        return cartService.getCart(userId);
    }

    @PostMapping("/items")
    public CartResponse addItem(@PathVariable Long userId, @Valid @RequestBody CartItemRequest request) {
        SecurityUtils.assertOwnerOrAdmin(userId);
        return cartService.addItem(userId, request.getProductId(), request.getQuantity());
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(@PathVariable Long userId, @PathVariable Long productId) {
        SecurityUtils.assertOwnerOrAdmin(userId);
        return cartService.removeItem(userId, productId);
    }

    @PostMapping("/checkout")
    public OrderResponse checkout(@PathVariable Long userId) {
        SecurityUtils.assertOwnerOrAdmin(userId);
        return cartService.checkout(userId);
    }
}
