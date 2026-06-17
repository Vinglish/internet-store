package com.store.service;

import com.store.dto.LoginResponse;
import com.store.entity.User;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import com.store.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserService userService, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(String email, String password) {
        User user = userService.findByEmailForLogin(email);
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw StoreException.of(StoreErrorCode.INVALID_CREDENTIALS);
        }
        var roles = userService.findRolesByUserId(user.getId());
        return new LoginResponse(jwtService.generateToken(user, roles));
    }
}
