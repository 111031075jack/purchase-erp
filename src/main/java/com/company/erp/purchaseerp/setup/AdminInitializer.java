package com.company.erp.purchaseerp.setup;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class AdminInitializer {

    private AdminInitializer(){

    }

    public static void main(String[] args) {

        System.out.println(
                "顯示名稱環境變數：" +
                        System.getenv("ERP_ADMIN_DISPLAY_NAME")
        );

        String username = requireEnvironmentVariable(
                "ERP_ADMIN_USERNAME"
        );

        String displayName = requireEnvironmentVariable(
          "ERP_ADMIN_DISPLAY_NAME"
        );

        String password = requireEnvironmentVariable(
          "ERP_ADMIN_PASSWORD"
        );

        if(password.length()<12){
            System.err.println("管理員密碼至少需要 12 個字元");
            return;
        }

        BCryptPasswordEncoder passwordEncoder =
                new BCryptPasswordEncoder();

        String passwordHash =
                passwordEncoder.encode(password);

        String insertUserSql = """
                INSERT INTO users(
                    username,
                    password_hash,
                    display_name
                )
                VALUES(?, ?, ?)
                """;

        String findAdminRoleSql = """
                SELECT id
                FROM roles
                WHERE code = 'ADMIN'
                """;

        String insertUserRoleSql = """
                INSERT INTO user_roles (user_id, role_id)
                VALUES(?, ?)
                """;

        try(Connection connection =
                    DatabaseConnection.getConnection()){

            connection.setAutoCommit(false);

            try{
                long userId;

                try(PreparedStatement pstmt =
                        connection.prepareStatement(
                                insertUserSql,
                                Statement.RETURN_GENERATED_KEYS
                        )) {

                    pstmt.setString(1, username);
                    pstmt.setString(2, passwordHash);
                    pstmt.setString(3, displayName);
                    pstmt.executeUpdate();

                    try(ResultSet generatedKeys =
                            pstmt.getGeneratedKeys()){

                        if(!generatedKeys.next()){
                            throw new IllegalStateException(
                                    "無法取得新管理員 ID"
                            );
                        }

                        userId = generatedKeys.getLong(1);
                    }

                }
                long adminRoleId;

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     findAdminRoleSql
                             );
                     ResultSet rs =
                             statement.executeQuery()){

                    if(!rs.next()){
                        throw new IllegalStateException(
                                "找不到 ADMIN 腳色"
                        );
                    }

                    adminRoleId = rs.getLong("id");
                }

                try(PreparedStatement pstmt =
                        connection.prepareStatement(
                                insertUserRoleSql
                        )){
                    pstmt.setLong(1, userId);
                    pstmt.setLong(2, adminRoleId);
                    pstmt.executeUpdate();
                }

                connection.commit();

                System.out.println("管理員建立成功！");
                System.out.println("帳號：" + username);
                System.out.println("顯示名稱：" + displayName);

            } catch (Exception e) {
                connection.rollback();
                throw e;
            }

        } catch (Exception e) {
            System.out.println("管理員建立失敗");
            e.printStackTrace();
        }



    }

    private static String requireEnvironmentVariable(String name){
        String value = System.getenv(name);

        if(value == null || value.isBlank()){
            throw new IllegalStateException(
                    "尚未設定環境變數" + name
            );
        }
        return  value.trim();
    }

}
