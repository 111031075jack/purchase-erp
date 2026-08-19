package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.time.LocalDateTime;
import java.util.Set;

@Value
public class User {

    long id;
    String username;
    String passwordHash;
    String displayName;

    long departmentId;
    String departmentCode;
    String departmentName;

    long positionId;
    String positionCode;
    String positionName;

    boolean active;
    boolean mustChangePassword;
    LocalDateTime passwordChangedAt;
    Set<String> roles;

    public User(
            long id,
            String username,
            String passwordHash,
            String displayName,
            long departmentId,
            String departmentCode,
            String departmentName,
            long positionId,
            String positionCode,
            String positionName,
            boolean active,
            boolean mustChangePassword,
            LocalDateTime passwordChangedAt,
            Set<String> roles
    ) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;

        this.departmentId = departmentId;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;

        this.positionId = positionId;
        this.positionCode = positionCode;
        this.positionName = positionName;

        this.active = active;
        this.mustChangePassword = mustChangePassword;
        this.passwordChangedAt = passwordChangedAt;
        this.roles = Set.copyOf(roles);
    }

    public boolean hasRole(String roleCode) {
        return roles.contains(roleCode);
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }
}