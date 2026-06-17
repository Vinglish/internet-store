package com.store.controller;

import com.store.dto.ApiMapper;
import com.store.dto.RegisterUserRequest;
import com.store.dto.TopUpRequest;
import com.store.dto.UpdateUserRequest;
import com.store.dto.OrderResponse;
import com.store.dto.UserResponse;
import com.store.dto.WalletResponse;
import com.store.entity.User;
import com.store.security.SecurityUtils;
import com.store.service.OrderService;
import com.store.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final OrderService orderService;

    public UserController(UserService userService, OrderService orderService) {
        this.userService = userService;
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody RegisterUserRequest request) {
        var user = userService.register(
                request.getUsername(),
                request.getEmail(),
                request.getPassword(),
                request.getInitialBalance(),
                request.getRoles()
        );
        return toResponse(user);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> list() {
        return userService.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        SecurityUtils.assertOwnerOrAdmin(id);
        return toResponse(userService.findById(id));
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        SecurityUtils.assertOwnerOrAdmin(id);
        var user = userService.update(id, request.getUsername(), request.getEmail());
        return toResponse(user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        userService.delete(id);
    }

    @PostMapping("/{id}/wallet/top-up")
    @PreAuthorize("hasRole('ADMIN')")
    public WalletResponse topUp(@PathVariable Long id, @Valid @RequestBody TopUpRequest request) {
        return ApiMapper.toWalletResponse(userService.topUpWallet(id, request.getAmount()));
    }

    @GetMapping("/{id}/orders")
    public List<OrderResponse> orders(@PathVariable Long id) {
        SecurityUtils.assertOwnerOrAdmin(id);
        return orderService.findByUserId(id);
    }

    private UserResponse toResponse(User user) {
        return ApiMapper.toUserResponse(
                user,
                userService.findWalletByUserId(user.getId()),
                userService.findRolesByUserId(user.getId())
        );
    }
}
