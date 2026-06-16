package com.store.controller;

import com.store.dto.OrderResponse;
import com.store.dto.UpdateOrderRequest;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import com.store.security.SecurityUtils;
import com.store.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<OrderResponse> list() {
        return orderService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public OrderResponse get(@PathVariable Long id) {
        OrderResponse order = orderService.findById(id);
        if (!SecurityUtils.isAdmin() && !order.getUserId().equals(SecurityUtils.currentUserId())) {
            throw StoreException.of(StoreErrorCode.ACCESS_DENIED);
        }
        return order;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderResponse update(@PathVariable Long id, @Valid @RequestBody UpdateOrderRequest request) {
        return orderService.updateStatus(id, request.getStatus());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        orderService.delete(id);
    }
}
