package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.Department;
import com.company.erp.purchaseerp.model.Role;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.DepartmentRepository;
import com.company.erp.purchaseerp.repository.PositionRepository;
import com.company.erp.purchaseerp.repository.RoleRepository;
import com.company.erp.purchaseerp.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class UserManagementService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final RoleRepository roleRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final PositionRepository positionRepository;

    public UserManagementService() {
        this.userRepository = new UserRepository();
        this.departmentRepository = new DepartmentRepository();
        this.roleRepository = new RoleRepository();
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.positionRepository =
                new PositionRepository();
    }

    public long createUser(
            User administrator,
            String username,
            String displayName,
            long departmentId,
            long positionId,
            Set<String> roleCodes,
            String temporaryPassword,
            String confirmPassword
    ) throws SQLException, UserManagementException {

        requireAdministrator(administrator);

        String normalizedUsername =
                username == null
                        ? ""
                        : username.trim()
                        .toLowerCase(Locale.ROOT);

        String normalizedDisplayName =
                displayName == null
                        ? ""
                        : displayName.trim();

        validateUsername(normalizedUsername);
        validateDisplayName(normalizedDisplayName);
        validateDepartment(departmentId);
        validatePosition(positionId);
        validateRoles(roleCodes);
        validatePassword(
                temporaryPassword,
                confirmPassword
        );

        if (userRepository
                .findByUsername(normalizedUsername)
                .isPresent()) {

            throw new UserManagementException(
                    "帳號已經存在"
            );
        }

        String passwordHash =
                passwordEncoder.encode(temporaryPassword);

        return userRepository.createUser(
                normalizedUsername,
                passwordHash,
                normalizedDisplayName,
                departmentId,
                positionId,
                Set.copyOf(roleCodes)
        );
    }

    private void requireAdministrator(User administrator)
            throws UserManagementException {

        if (administrator == null ||
                !administrator.isActive() ||
                !administrator.isAdmin()) {

            throw new UserManagementException(
                    "只有系統管理員可以建立使用者"
            );
        }
    }

    private void validateUsername(String username)
            throws UserManagementException {

        if (username.isBlank()) {
            throw new UserManagementException(
                    "請輸入登入帳號"
            );
        }

        if (!username.matches(
                "[a-z][a-z0-9._-]{2,49}"
        )) {
            throw new UserManagementException(
                    "帳號必須以英文字母開頭，" +
                            "長度為 3～50，只能包含英文、數字、._-"
            );
        }
    }

    private void validateDisplayName(String displayName)
            throws UserManagementException {

        if (displayName.isBlank()) {
            throw new UserManagementException(
                    "請輸入使用者名稱"
            );
        }

        if (displayName.length() > 100) {
            throw new UserManagementException(
                    "使用者名稱最多 100 個字元"
            );
        }

        if (displayName.chars().anyMatch(
                Character::isISOControl
        )) {
            throw new UserManagementException(
                    "使用者名稱含有不允許的控制字元"
            );
        }
    }

    private void validateDepartment(long departmentId)
            throws SQLException, UserManagementException {

        boolean departmentExists =
                departmentRepository.findAll()
                        .stream()
                        .anyMatch(department ->
                                department.getId() ==
                                        departmentId
                                        && department.isActive()
                        );

        if (!departmentExists) {
            throw new UserManagementException(
                    "請選擇有效的部門"
            );
        }
    }

    private void validateRoles(Set<String> roleCodes)
            throws SQLException, UserManagementException {

        if (roleCodes == null || roleCodes.isEmpty()) {
            throw new UserManagementException(
                    "至少需要選擇一個角色"
            );
        }

        Set<String> validRoleCodes =
                roleRepository.findAll()
                        .stream()
                        .map(Role::getCode)
                        .collect(Collectors.toSet());

        if (!validRoleCodes.containsAll(roleCodes)) {
            throw new UserManagementException(
                    "包含不存在的角色"
            );
        }
    }

    private void validatePassword(
            String password,
            String confirmPassword
    ) throws UserManagementException {

        if (password == null || password.isEmpty()) {
            throw new UserManagementException(
                    "請輸入臨時密碼"
            );
        }

        if (!password.equals(confirmPassword)) {
            throw new UserManagementException(
                    "臨時密碼與確認密碼不一致"
            );
        }

        if (password.length() < 12) {
            throw new UserManagementException(
                    "臨時密碼至少需要 12 個字元"
            );
        }

        int passwordBytes =
                password.getBytes(
                        StandardCharsets.UTF_8
                ).length;

        if (passwordBytes > 72) {
            throw new UserManagementException(
                    "密碼的 UTF-8 編碼不可超過 72 bytes"
            );
        }
    }

    private void validatePosition(long positionId)
            throws SQLException, UserManagementException {

        boolean positionExists =
                positionRepository.findAll()
                        .stream()
                        .anyMatch(position ->
                                position.getId() == positionId
                                        && position.isActive()
                        );

        if (!positionExists) {
            throw new UserManagementException(
                    "請選擇有效的職稱"
            );
        }
    }

    public List<User> findAllUsers(
            User administrator
    ) throws UserManagementException {

        requireAdministrator(administrator);

        try {
            return userRepository.findAll();

        } catch (SQLException exception) {
            throw new UserManagementException(
                    "讀取使用者清單失敗",
                    exception
            );
        }
    }

    public void changeUserActiveStatus(
            User administrator,
            User targetUser,
            boolean active
    ) throws UserManagementException {

        requireAdministrator(administrator);

        if (targetUser == null) {
            throw new UserManagementException(
                    "請選擇要操作的使用者"
            );
        }

        if (!active &&
                administrator.getId() == targetUser.getId()) {
            throw new UserManagementException(
                    "不能停用目前登入的管理員帳號"
            );
        }

        try {
            if (!active &&
                    targetUser.isActive() &&
                    targetUser.isAdmin() &&
                    userRepository.countActiveAdministrators() <= 1) {

                throw new UserManagementException(
                        "不能停用系統中最後一位有效管理員"
                );
            }

            userRepository.updateActiveStatus(
                    targetUser.getId(),
                    active
            );

        } catch (SQLException exception) {
            throw new UserManagementException(
                    "更新使用者狀態失敗",
                    exception
            );
        }
    }

    public void updateUser(
            User administrator,
            User targetUser,
            String displayName,
            long departmentId,
            long positionId,
            Set<String> roleCodes
    ) throws UserManagementException {

        requireAdministrator(administrator);

        if (targetUser == null) {
            throw new UserManagementException(
                    "請選擇要修改的使用者"
            );
        }

        String normalizedDisplayName =
                displayName == null ? "" : displayName.trim();

        try {
            validateDisplayName(normalizedDisplayName);
            validateDepartment(departmentId);
            validatePosition(positionId);
            validateRoles(roleCodes);

            boolean removesAdminRole =
                    targetUser.isAdmin()
                            && !roleCodes.contains("ADMIN");

            if (removesAdminRole &&
                    administrator.getId() == targetUser.getId()) {
                throw new UserManagementException(
                        "不能移除目前登入帳號的管理員角色"
                );
            }

            if (removesAdminRole &&
                    targetUser.isActive() &&
                    userRepository.countActiveAdministrators() <= 1) {
                throw new UserManagementException(
                        "不能移除系統最後一位有效管理員的角色"
                );
            }

            userRepository.updateUserDetails(
                    targetUser.getId(),
                    normalizedDisplayName,
                    departmentId,
                    positionId,
                    Set.copyOf(roleCodes)
            );

        } catch (SQLException exception) {
            throw new UserManagementException(
                    "修改使用者資料失敗",
                    exception
            );
        }
    }

}
