package com.store.dto;

import com.store.entity.Role;
import com.store.entity.*;

import java.util.List;

public final class ApiMapper {

    private ApiMapper() {
    }

    public static UserResponse toUserResponse(User user, Wallet wallet, List<Role> roles) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                roles.stream().map(Role::name).toList(),
                wallet != null ? toWalletResponse(wallet) : null
        );
    }

    public static WalletResponse toWalletResponse(Wallet wallet) {
        return new WalletResponse(wallet.getId(), wallet.getBalance(), wallet.getVersion());
    }

    public static ProductResponse toProductResponse(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getPrice(), p.getStockQuantity());
    }

    public static CartResponse toCartResponse(Cart cart, List<CartItem> items) {
        List<CartItemResponse> itemResponses = items.stream()
                .map(i -> new CartItemResponse(
                        i.getId(),
                        i.getProduct().getId(),
                        i.getProduct().getName(),
                        i.getQuantity(),
                        i.getProduct().getPrice().multiply(java.math.BigDecimal.valueOf(i.getQuantity()))
                ))
                .toList();
        java.math.BigDecimal total = itemResponses.stream()
                .map(CartItemResponse::getLineTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        return new CartResponse(cart.getId(), itemResponses, total);
    }

    public static OrderResponse toOrderResponse(ShopOrder order, List<OrderItem> items) {
        List<OrderItemResponse> itemResponses = items.stream()
                .map(i -> new OrderItemResponse(
                        i.getProduct().getId(),
                        i.getProduct().getName(),
                        i.getQuantity(),
                        i.getPriceAtPurchase()
                ))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getUser().getId(),
                order.getStatus().name(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                itemResponses);
    }

    public static CommentResponse toCommentResponse(ProductComment c) {
        return new CommentResponse(
                c.getId(),
                c.getAuthor().getId(),
                c.getAuthor().getUsername(),
                c.getText(),
                c.getCreatedAt(),
                c.getLikeCount()
        );
    }
}
