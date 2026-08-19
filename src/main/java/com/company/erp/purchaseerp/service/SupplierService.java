package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.Supplier;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.SupplierRepository;

import java.sql.SQLException;
import java.util.Locale;

public class SupplierService {

    private final SupplierRepository repository = new SupplierRepository();

    public long create(
            User user, String code, String name, String taxId,
            String contactPerson, String phone, String email,
            String address, String remark
    ) throws SQLException, SupplierManagementException {
        requireManager(user);

        return repository.insert(
                normalizeCode(code),
                required(name, "供應商名稱", 2, 200),
                optional(taxId, "統一編號", 20),
                optional(contactPerson, "聯絡人", 100),
                optional(phone, "電話", 50),
                validateEmail(email),
                optional(address, "地址", 500),
                optional(remark, "備註", 1000)
        );
    }

    public void update(
            User user, Supplier supplier, String name, String taxId,
            String contactPerson, String phone, String email,
            String address, String remark
    ) throws SQLException, SupplierManagementException {
        requireManager(user);
        if (supplier == null) {
            throw new SupplierManagementException("請選擇要修改的供應商");
        }

        repository.update(
                supplier.getId(),
                required(name, "供應商名稱", 2, 200),
                optional(taxId, "統一編號", 20),
                optional(contactPerson, "聯絡人", 100),
                optional(phone, "電話", 50),
                validateEmail(email),
                optional(address, "地址", 500),
                optional(remark, "備註", 1000)
        );
    }

    public void changeActiveStatus(
            User user,
            Supplier supplier,
            boolean active
    ) throws SQLException, SupplierManagementException {
        requireManager(user);
        if (supplier == null) {
            throw new SupplierManagementException("請選擇要操作的供應商");
        }

        if (!active) {
            int count = repository.countActiveCatalogItems(supplier.getId());
            if (count > 0) {
                throw new SupplierManagementException(
                        "此供應商仍是 " + count
                                + " 個啟用品項的預設供應商，請先調整品項"
                );
            }
        }

        repository.updateActiveStatus(supplier.getId(), active);
    }

    private void requireManager(User user)
            throws SupplierManagementException {
        if (user == null || !user.isActive()
                || (!user.isAdmin() && !user.hasRole("PURCHASER"))) {
            throw new SupplierManagementException(
                    "只有採購人員或系統管理員可以維護供應商"
            );
        }
    }

    private String normalizeCode(String value)
            throws SupplierManagementException {
        String code = value == null ? ""
                : value.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9][A-Z0-9._-]{1,29}")) {
            throw new SupplierManagementException(
                    "供應商代碼需為 2～30 字元，只能包含英文、數字、._-"
            );
        }
        return code;
    }

    private String validateEmail(String value)
            throws SupplierManagementException {
        String email = optional(value, "Email", 200);
        if (email != null && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new SupplierManagementException("Email 格式不正確");
        }
        return email;
    }

    private String required(String value, String name, int min, int max)
            throws SupplierManagementException {
        String text = value == null ? "" : value.trim();
        if (text.length() < min || text.length() > max) {
            throw new SupplierManagementException(
                    name + "長度需為 " + min + "～" + max + " 個字元"
            );
        }
        rejectControls(text, name);
        return text;
    }

    private String optional(String value, String name, int max)
            throws SupplierManagementException {
        if (value == null || value.isBlank()) return null;
        String text = value.trim();
        if (text.length() > max) {
            throw new SupplierManagementException(name + "最多 " + max + " 個字元");
        }
        rejectControls(text, name);
        return text;
    }

    private void rejectControls(String value, String name)
            throws SupplierManagementException {
        boolean invalid = value.chars().anyMatch(character ->
                Character.isISOControl(character)
                        && character != '\n'
                        && character != '\r'
                        && character != '\t');
        if (invalid) {
            throw new SupplierManagementException(name + "包含不允許的控制字元");
        }
    }
}
