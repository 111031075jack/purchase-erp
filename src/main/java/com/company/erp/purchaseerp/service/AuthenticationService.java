package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.SQLException;
import java.util.Optional;

public class AuthenticationService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthenticationService() {
        this.userRepository = new UserRepository();
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public User authenticate(String username, String password)
            throws SQLException, AuthenticationException {

        String normalizedUsername =
                username == null ? "" : username.trim();

        if (normalizedUsername.isBlank() ||
                password == null ||
                password.isBlank()) {

            throw new AuthenticationException(
                    "請輸入帳號與密碼"
            );
        }

        Optional<User> optionalUser =
                userRepository.findByUsername(normalizedUsername);

        if (optionalUser.isEmpty()) {
            throw new AuthenticationException(
                    "帳號或密碼錯誤"
            );
        }

        User user = optionalUser.get();

        boolean passwordMatches =
                passwordEncoder.matches(
                        password,
                        user.getPasswordHash()
                );

        if (!passwordMatches) {
            throw new AuthenticationException(
                    "帳號或密碼錯誤"
            );
        }

        if (!user.isActive()) {
            throw new AuthenticationException(
                    "此帳號已停用，請聯絡系統管理員"
            );
        }

        if (user.getRoles().isEmpty()) {
            throw new AuthenticationException(
                    "此帳號尚未被指派任何角色"
            );
        }

        return user;
    }
}