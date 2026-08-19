package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DepartmentRepository {

    public List<Department> findAll() throws SQLException{
        String sql = """
                SELECT id, code, name, active
                FROM departments
                ORDER BY id
                """;

        List<Department> departments = new ArrayList<>();

        try(
                Connection conn =
                        DatabaseConnection.getConnection();

                PreparedStatement pstmt =
                        conn.prepareStatement(sql);

                ResultSet rs =
                        pstmt.executeQuery()
                ) {
            while(rs.next()){
                Department department = new Department(
                  rs.getLong("id"),
                  rs.getString("code"),
                  rs.getString("name"),
                  rs.getBoolean("active")
                );

                departments.add(department);
            }
        }

        return departments;
    }

    public void insert(String code, String name) throws SQLException {
        String sql = """
                INSERT INTO departments(code, name)
                VALUES(?, ?)
                """;

        try(
                Connection conn =
                        DatabaseConnection.getConnection();

                PreparedStatement pstmt =
                        conn.prepareStatement(sql)
                ){
            pstmt.setString(1, code);
            pstmt.setString(2, name);

            int affectedRows = pstmt.executeUpdate();

            if(affectedRows != 1){
                throw new SQLException("新增部門失敗,異動筆數:" + affectedRows);
            }
        }

    }

    public void updateName(
            long departmentId,
            String name
    ) throws SQLException {
        String sql = """
                UPDATE departments
                SET name = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, name);
            statement.setLong(2, departmentId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要修改的部門");
            }
        }
    }

    public int countActiveUsers(long departmentId)
            throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM users
                WHERE department_id = ?
                  AND active = TRUE
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, departmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public void updateActiveStatus(
            long departmentId,
            boolean active
    ) throws SQLException {
        String sql = """
                UPDATE departments
                SET active = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, active);
            statement.setLong(2, departmentId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要更新的部門");
            }
        }
    }

}
