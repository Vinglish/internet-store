package com.store.config;

import com.store.entity.UserRole;
import com.store.service.ProductService;
import com.store.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DemoDataLoader implements CommandLineRunner {

    private final UserService userService;
    private final ProductService productService;

    public DemoDataLoader(UserService userService, ProductService productService) {
        this.userService = userService;
        this.productService = productService;
    }

    @Override
    public void run(String... args) {
        if (!userService.findAll().isEmpty()) {
            return;
        }

        userService.register("Admin", "admin@store.local", "admin123", BigDecimal.ZERO, UserRole.ADMIN);
        userService.register("Student", "student@store.local", "student123", new BigDecimal("50000"), UserRole.USER);

        productService.create("KB-001", "Mechanical Keyboard", "RGB switches", new BigDecimal("4500"), 20);
        productService.create("MS-042", "Wireless Mouse", "Ergonomic", new BigDecimal("1200"), 50);
        productService.create("HD-100", "USB Headset", "Noise cancelling", new BigDecimal("2800"), 15);
    }
}
