package com.company.erp.purchaseerp.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.Properties;

public class DatabaseConnection {

    private static final Path CONFIG_PATH = Path.of(
            System.getenv().getOrDefault("APPDATA", System.getProperty("user.home")),
            "PurchaseERP",
            "database.properties"
    );
    private static final Properties CONFIG = loadConfiguration();
    private static final String URL = configurationValue("ERP_DB_URL", "url");
    private static final String USER = configurationValue("ERP_DB_USER", "user");
    private static final String PASSWORD = configurationValue("ERP_DB_PASSWORD", "password");

    private DatabaseConnection(){

    }

    private static void requireConfiguration() {
        if (isBlank(URL) || isBlank(USER) || isBlank(PASSWORD)) {
            throw new IllegalStateException("尚未設定資料庫連線，請檢查 " + CONFIG_PATH);
        }
    }

    private static Properties loadConfiguration() {
        Properties properties = new Properties();
        if (!Files.isRegularFile(CONFIG_PATH)) return properties;

        try (InputStream input = Files.newInputStream(CONFIG_PATH)) {
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new IllegalStateException("無法讀取資料庫設定檔：" + CONFIG_PATH, e);
        }
    }

    private static String configurationValue(String environmentName, String propertyName) {
        String environmentValue = System.getenv(environmentName);
        return isBlank(environmentValue) ? CONFIG.getProperty(propertyName) : environmentValue;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static Connection getConnection() throws SQLException {
        requireConfiguration();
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

