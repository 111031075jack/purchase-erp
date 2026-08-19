package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.User;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class UserRepository {

    public Optional<User> findByUsername(String username)
            throws SQLException {

        String sql = """
        SELECT
            u.id,
            u.username,
            u.password_hash,
            u.display_name,
            d.id AS department_id,
            d.code AS department_code,
            d.name AS department_name,
            p.id AS position_id,
            p.code AS position_code,
            p.name AS position_name,
            u.active,
            u.must_change_password,
            u.password_changed_at,
            r.code AS role_code
        FROM users u
        JOIN departments d
            ON d.id = u.department_id
        JOIN positions p
            ON p.id = u.position_id
        LEFT JOIN user_roles ur
            ON ur.user_id = u.id
        LEFT JOIN roles r
            ON r.id = ur.role_id
        WHERE u.username = ?
        """;

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setString(1, username);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                if (!resultSet.next()) {
                    return Optional.empty();
                }

                long id = resultSet.getLong("id");

                String storedUsername =
                        resultSet.getString("username");

                String passwordHash =
                        resultSet.getString("password_hash");

                String displayName =
                        resultSet.getString("display_name");

                boolean active =
                        resultSet.getBoolean("active");

                boolean mustChangePassword =
                        resultSet.getBoolean(
                                "must_change_password"
                        );

                Timestamp passwordChangedTimestamp =
                        resultSet.getTimestamp(
                                "password_changed_at"
                        );

                LocalDateTime passwordChangedAt =
                        passwordChangedTimestamp == null
                                ? null
                                : passwordChangedTimestamp
                                .toLocalDateTime();

                long positionId =
                        resultSet.getLong("position_id");

                String positionCode =
                        resultSet.getString("position_code");

                String positionName =
                        resultSet.getString("position_name");

                Set<String> roles = new HashSet<>();

                long departmentId =
                        resultSet.getLong("department_id");

                String departmentCode =
                        resultSet.getString("department_code");

                String departmentName =
                        resultSet.getString("department_name");


                do {
                    String roleCode =
                            resultSet.getString("role_code");

                    if (roleCode != null) {
                        roles.add(roleCode);
                    }
                } while (resultSet.next());


                User user = new User(
                        id,
                        storedUsername,
                        passwordHash,
                        displayName,
                        departmentId,
                        departmentCode,
                        departmentName,
                        positionId,
                        positionCode,
                        positionName,
                        active,
                        mustChangePassword,
                        passwordChangedAt,
                        roles
                );

                return Optional.of(user);
            }
        }
    }

    public void changePassword(
            long userId,
            String passwordHash
    ) throws SQLException {

        String sql = """
            UPDATE users
            SET
                password_hash = ?,
                must_change_password = FALSE,
                password_changed_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setString(1, passwordHash);
            statement.setLong(2, userId);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException(
                        "修改密碼失敗，找不到指定使用者"
                );
            }
        }
    }


    public void resetPasswordByAdmin(
            long userId,
            String temporaryPasswordHash
    ) throws SQLException {

        String sql = """
            UPDATE users
            SET
                password_hash = ?,
                must_change_password = TRUE,
                password_changed_at = NULL
            WHERE id = ?
            """;

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setString(1, temporaryPasswordHash);
            statement.setLong(2, userId);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException(
                        "重設密碼失敗，找不到指定使用者"
                );
            }
        }
    }

    public long createUser(
            String username,
            String passwordHash,
            String displayName,
            long departmentId,
            long positionId,
            Set<String> roleCodes
    ) throws SQLException {

        String insertUserSql = """
        INSERT INTO users (
            username,
            password_hash,
            display_name,
            department_id,
            position_id,
            active,
            must_change_password
        )
        VALUES (?, ?, ?, ?, ?, TRUE, TRUE)
        """;

        String insertUserRoleSql = """
            INSERT INTO user_roles (
                user_id,
                role_id
            )
            SELECT ?, id
            FROM roles
            WHERE code = ?
            """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                long userId;

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     insertUserSql,
                                     Statement.RETURN_GENERATED_KEYS
                             )) {

                    statement.setString(1, username);
                    statement.setString(2, passwordHash);
                    statement.setString(3, displayName);
                    statement.setLong(4, departmentId);
                    statement.setLong(5, positionId);
                    int affectedRows =
                            statement.executeUpdate();

                    if (affectedRows != 1) {
                        throw new SQLException(
                                "建立使用者失敗"
                        );
                    }

                    try (ResultSet generatedKeys =
                                 statement.getGeneratedKeys()) {

                        if (!generatedKeys.next()) {
                            throw new SQLException(
                                    "無法取得新使用者 ID"
                            );
                        }

                        userId = generatedKeys.getLong(1);
                    }
                }

                for (String roleCode : roleCodes) {
                    try (PreparedStatement statement =
                                 connection.prepareStatement(
                                         insertUserRoleSql
                                 )) {

                        statement.setLong(1, userId);
                        statement.setString(2, roleCode);

                        int affectedRows =
                                statement.executeUpdate();

                        if (affectedRows != 1) {
                            throw new SQLException(
                                    "找不到角色：" + roleCode
                            );
                        }
                    }
                }

                connection.commit();
                return userId;

            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public List<User> findAll() throws SQLException {
        String sql = """
                SELECT
                    u.id,
                    u.username,
                    u.password_hash,
                    u.display_name,
                    u.department_id,
                    d.code AS department_code,
                    d.name AS department_name,
                    u.position_id,
                    p.code AS position_code,
                    p.name AS position_name,
                    u.active,
                    u.must_change_password,
                    u.password_changed_at,
                    GROUP_CONCAT(
                        r.code
                        ORDER BY r.id
                        SEPARATOR ','
                    ) AS role_codes
                FROM users u
                JOIN departments d ON d.id = u.department_id
                JOIN positions p ON p.id = u.position_id
                LEFT JOIN user_roles ur ON ur.user_id = u.id
                LEFT JOIN roles r ON r.id = ur.role_id
                GROUP BY
                    u.id,
                    u.username,
                    u.password_hash,
                    u.display_name,
                    u.department_id,
                    d.code,
                    d.name,
                    u.position_id,
                    p.code,
                    p.name,
                    u.active,
                    u.must_change_password,
                    u.password_changed_at
                ORDER BY u.id
                """;

        List<User> users = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                Set<String> roles = new HashSet<>();
                String roleCodes = resultSet.getString("role_codes");

                if (roleCodes != null && !roleCodes.isBlank()) {
                    roles.addAll(Arrays.asList(roleCodes.split(",")));
                }

                Timestamp passwordChangedTimestamp =
                        resultSet.getTimestamp("password_changed_at");

                User user = new User(
                        resultSet.getLong("id"),
                        resultSet.getString("username"),
                        resultSet.getString("password_hash"),
                        resultSet.getString("display_name"),
                        resultSet.getLong("department_id"),
                        resultSet.getString("department_code"),
                        resultSet.getString("department_name"),
                        resultSet.getLong("position_id"),
                        resultSet.getString("position_code"),
                        resultSet.getString("position_name"),
                        resultSet.getBoolean("active"),
                        resultSet.getBoolean("must_change_password"),
                        passwordChangedTimestamp == null
                                ? null
                                : passwordChangedTimestamp.toLocalDateTime(),
                        roles
                );

                users.add(user);
            }
        }

        return users;
    }

    public int countActiveAdministrators() throws SQLException {
        String sql = """
                SELECT COUNT(DISTINCT u.id)
                FROM users u
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id
                WHERE u.active = TRUE
                  AND r.code = 'ADMIN'
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            resultSet.next();
            return resultSet.getInt(1);
        }
    }

    public void updateActiveStatus(
            long userId,
            boolean active
    ) throws SQLException {
        String sql = """
                UPDATE users
                SET active = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, active);
            statement.setLong(2, userId);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException("找不到要更新的使用者");
            }
        }
    }

    public void updateUserDetails(
            long userId,
            String displayName,
            long departmentId,
            long positionId,
            Set<String> roleCodes
    ) throws SQLException {
        String updateUserSql = """
                UPDATE users
                SET display_name = ?,
                    department_id = ?,
                    position_id = ?
                WHERE id = ?
                """;

        String deleteRolesSql = """
                DELETE FROM user_roles
                WHERE user_id = ?
                """;

        String insertRoleSql = """
                INSERT INTO user_roles (user_id, role_id)
                SELECT ?, id
                FROM roles
                WHERE code = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement =
                             connection.prepareStatement(updateUserSql)) {

                    statement.setString(1, displayName);
                    statement.setLong(2, departmentId);
                    statement.setLong(3, positionId);
                    statement.setLong(4, userId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("找不到要修改的使用者");
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteRolesSql)) {
                    statement.setLong(1, userId);
                    statement.executeUpdate();
                }

                for (String roleCode : roleCodes) {
                    try (PreparedStatement statement =
                                 connection.prepareStatement(insertRoleSql)) {

                        statement.setLong(1, userId);
                        statement.setString(2, roleCode);

                        if (statement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "找不到角色：" + roleCode
                            );
                        }
                    }
                }

                connection.commit();

            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }


}
