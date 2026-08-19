package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.model.Department;
import com.company.erp.purchaseerp.repository.DepartmentRepository;

import java.sql.SQLException;
import java.util.Locale;
import java.util.List;

public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(){
        this.departmentRepository = new DepartmentRepository();
    }

    public void createDepartment(
            User administrator,
            String code,
            String name
    ) throws SQLException, DepartmentManagementException {

        requireAdministrator(administrator);

        String normalizedCode =
                code == null ? "" : code.trim().toUpperCase(Locale.ROOT);

        String normalizedName = normalizeAndValidateName(name);

        if(!normalizedCode.matches(
                "[A-Z][A-Z0-9_-]{1,19}"
        )){
            throw new DepartmentManagementException(
                    "部門代碼需為 2～20 字元，" +
                    "以英文字母開頭，只能包含英文、數字、_、-"
            );
        }

        departmentRepository.insert(
                normalizedCode,
                normalizedName
        );

    }

    public List<Department> findAllDepartments()
            throws SQLException {
        return departmentRepository.findAll();
    }

    public void updateDepartmentName(
            User administrator,
            Department department,
            String name
    ) throws SQLException, DepartmentManagementException {

        requireAdministrator(administrator);

        if (department == null) {
            throw new DepartmentManagementException(
                    "請選擇要修改的部門"
            );
        }

        String normalizedName = normalizeAndValidateName(name);

        departmentRepository.updateName(
                department.getId(),
                normalizedName
        );
    }

    public void changeDepartmentActiveStatus(
            User administrator,
            Department department,
            boolean active
    ) throws SQLException, DepartmentManagementException {

        requireAdministrator(administrator);

        if (department == null) {
            throw new DepartmentManagementException(
                    "請選擇要操作的部門"
            );
        }

        if (!active) {
            int activeUserCount =
                    departmentRepository.countActiveUsers(
                            department.getId()
                    );

            if (activeUserCount > 0) {
                throw new DepartmentManagementException(
                        "此部門仍有 " + activeUserCount
                                + " 位啟用中的使用者，請先調整人員部門或停用帳號"
                );
            }
        }

        departmentRepository.updateActiveStatus(
                department.getId(),
                active
        );
    }

    private String normalizeAndValidateName(String name)
            throws DepartmentManagementException {

        String normalizedName =
                name == null ? "" : name.trim();

        if (normalizedName.length() < 2 ||
                normalizedName.length() > 100) {
            throw new DepartmentManagementException(
                    "部門名稱需為 2～100 個字元"
            );
        }

        if (normalizedName.chars().anyMatch(
                Character::isISOControl
        )) {
            throw new DepartmentManagementException(
                    "部門名稱含有不允許的控制字元"
            );
        }

        return normalizedName;
    }

    public void requireAdministrator(User user) throws DepartmentManagementException {

        if(user == null ||
            !user.isActive() ||
            !user.isAdmin()){

            throw new DepartmentManagementException(
                    "只有系統管理員可以管理部門"
            );

        }

    }

}
