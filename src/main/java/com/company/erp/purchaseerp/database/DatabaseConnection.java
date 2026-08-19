package com.company.erp.purchaseerp.database;

import java.sql.*;

public class DatabaseConnection {

    private static final String URL =
            System.getenv("ERP_DB_URL");

    private static final String USER =
            System.getenv("ERP_DB_USER");

    private static final String PASSWORD =
            System.getenv("ERP_DB_PASSWORD");

    private DatabaseConnection(){

    }

    public static Connection getConnection() throws SQLException {
        if(URL == null || USER == null || PASSWORD == null){
            throw new IllegalStateException(
                    "尚未設定 ERP_DB_URL、ERP_DB_USER 或 ERP_DB_PASSWORD"
            );
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void main(String[] args) {
        String sql = """
                SELECT id, code, name, active
                FROM departments
                ORDER by id
                """;

        try(
                Connection connection = getConnection();
                PreparedStatement pstmt = connection.prepareStatement(sql);
                ResultSet resultSet = pstmt.executeQuery()){
            System.out.println("MySQL 連線成功!");

            while(resultSet.next()){
                long id = resultSet.getLong("id");
                String code = resultSet.getString("code");
                String name = resultSet.getString("name");
                boolean active = resultSet.getBoolean("active");

                System.out.printf(
                        "ID:%d, 代碼:%s, 名稱:%s, 啟用:%s%n",
                        id,
                        code,
                        name,
                        active ? "是" : "否"
                );

            }

        } catch (Exception e) {
            System.out.println("查詢失敗: ");
            e.printStackTrace();
        }
    }
}

