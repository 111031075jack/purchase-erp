package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.Position;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PositionRepository {

    public List<Position> findAll() throws SQLException {
        String sql = """
                SELECT
                    id,
                    code,
                    name,
                    level_order,
                    active
                FROM positions
                ORDER BY level_order DESC, id
                """;

        List<Position> positions =
                new ArrayList<>();

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {
            while (resultSet.next()) {
                Position position = new Position(
                        resultSet.getLong("id"),
                        resultSet.getString("code"),
                        resultSet.getString("name"),
                        resultSet.getInt("level_order"),
                        resultSet.getBoolean("active")
                );

                positions.add(position);
            }
        }

        return positions;
    }

    public void insert(
            String code,
            String name,
            int levelOrder
    ) throws SQLException {
        String sql = """
                INSERT INTO positions (code, name, level_order)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, code);
            statement.setString(2, name);
            statement.setInt(3, levelOrder);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("新增職稱失敗");
            }
        }
    }

    public void update(
            long positionId,
            String name,
            int levelOrder
    ) throws SQLException {
        String sql = """
                UPDATE positions
                SET name = ?, level_order = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, name);
            statement.setInt(2, levelOrder);
            statement.setLong(3, positionId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要修改的職稱");
            }
        }
    }

    public int countActiveUsers(long positionId) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM users
                WHERE position_id = ?
                  AND active = TRUE
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, positionId);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public void updateActiveStatus(
            long positionId,
            boolean active
    ) throws SQLException {
        String sql = """
                UPDATE positions
                SET active = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, active);
            statement.setLong(2, positionId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要更新的職稱");
            }
        }
    }
}
