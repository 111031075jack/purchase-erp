package com.company.erp.purchaseerp.setup;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public final class PasswordResetTool {

    private PasswordResetTool() {
    }

    public static void main(String[] args) {
        String username = requireUsername(
                "ERP_RESET_USERNAME"
        );

        String newPassword = requirePassword(
                "ERP_RESET_PASSWORD"
        );

        if (newPassword.length() < 12) {
            System.err.println("新密碼至少需要 12 個字元");
            return;
        }

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String passwordHash =
                encoder.encode(newPassword);

        String updateSql = """
                UPDATE users
                SET
                    password_hash = ?,
                    must_change_password = TRUE,
                    password_changed_at = NULL
                WHERE username = ?
                """;

        String verifySql = """
                SELECT password_hash
                FROM users
                WHERE username = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (
                    PreparedStatement updateStatement =
                            connection.prepareStatement(updateSql)
            ) {
                updateStatement.setString(1, passwordHash);
                updateStatement.setString(2, username);

                int affectedRows =
                        updateStatement.executeUpdate();

                if (affectedRows != 1) {
                    connection.rollback();
                    System.err.println(
                            "密碼重設失敗：找不到帳號或資料異常"
                    );
                    return;
                }
            }

            try (
                    PreparedStatement verifyStatement =
                            connection.prepareStatement(verifySql)
            ) {
                verifyStatement.setString(1, username);

                try (ResultSet resultSet =
                             verifyStatement.executeQuery()) {

                    if (!resultSet.next()) {
                        connection.rollback();
                        System.err.println("重設後找不到帳號");
                        return;
                    }

                    String storedHash =
                            resultSet.getString("password_hash");

                    boolean matches =
                            encoder.matches(
                                    newPassword,
                                    storedHash
                            );

                    if (!matches) {
                        connection.rollback();
                        System.err.println(
                                "重設後 BCrypt 驗證失敗，已取消修改"
                        );
                        return;
                    }
                }
            }

            connection.commit();

            System.out.println("管理員密碼重設成功");
            System.out.println("BCrypt 驗證結果：true");
            System.out.println("帳號：" + username);

        } catch (Exception exception) {
            System.err.println("密碼重設失敗");
            exception.printStackTrace();
        }
    }

    private static String requireUsername(String name) {
        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "尚未設定環境變數：" + name
            );
        }

        return value.trim();
    }

    private static String requirePassword(String name) {
        String value = System.getenv(name);

        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                    "尚未設定環境變數：" + name
            );
        }

        return value;
    }
}