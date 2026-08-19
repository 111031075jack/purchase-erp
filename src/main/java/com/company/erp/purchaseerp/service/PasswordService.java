package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

public class PasswordService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public PasswordService() {
        this.userRepository = new UserRepository();
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public void changeOwnPassword(
            User currentUser,
            String currentPassword,
            String newPassword,
            String confirmPassword
    ) throws SQLException, PasswordValidationException {

        if (currentUser == null) {
            throw new PasswordValidationException(
                    "目前沒有登入使用者"
            );
        }

        if (currentPassword == null ||
                currentPassword.isBlank()) {
            throw new PasswordValidationException(
                    "請輸入目前密碼"
            );
        }

        boolean currentPasswordMatches =
                passwordEncoder.matches(
                        currentPassword,
                        currentUser.getPasswordHash()
                );

        if (!currentPasswordMatches) {
            throw new PasswordValidationException(
                    "目前密碼不正確"
            );
        }

        validateNewPassword(
                newPassword,
                confirmPassword
        );

        if (passwordEncoder.matches(
                newPassword,
                currentUser.getPasswordHash()
        )) {
            throw new PasswordValidationException(
                    "新密碼不可與目前密碼相同"
            );
        }

        String newPasswordHash =
                passwordEncoder.encode(newPassword);

        userRepository.changePassword(
                currentUser.getId(),
                newPasswordHash
        );
    }

    public void resetPasswordByAdmin(
            User administrator,
            long targetUserId,
            String temporaryPassword,
            String confirmPassword
    ) throws SQLException, PasswordValidationException {

        if (administrator == null ||
                !administrator.isActive() ||
                !administrator.isAdmin()) {
            throw new PasswordValidationException(
                    "只有系統管理員可以重設密碼"
            );
        }

        if (administrator.getId() == targetUserId) {
            throw new PasswordValidationException(
                    "管理員不能在此重設自己的密碼，請使用修改密碼功能"
            );
        }

        validateNewPassword(
                temporaryPassword,
                confirmPassword
        );

        String temporaryPasswordHash =
                passwordEncoder.encode(temporaryPassword);

        userRepository.resetPasswordByAdmin(
                targetUserId,
                temporaryPasswordHash
        );
    }

    private void validateNewPassword(
            String password,
            String confirmPassword
    ) throws PasswordValidationException {

        if (password == null || password.isBlank()) {
            throw new PasswordValidationException(
                    "請輸入新密碼"
            );
        }

        if (!password.equals(confirmPassword)) {
            throw new PasswordValidationException(
                    "新密碼與確認密碼不一致"
            );
        }

        if (password.length() < 12) {
            throw new PasswordValidationException(
                    "密碼至少需要 12 個字元"
            );
        }

        int passwordBytes =
                password.getBytes(
                        StandardCharsets.UTF_8
                ).length;

        if (passwordBytes > 72) {
            throw new PasswordValidationException(
                    "密碼內容過長，UTF-8 編碼不可超過 72 bytes"
            );
        }
    }
}
