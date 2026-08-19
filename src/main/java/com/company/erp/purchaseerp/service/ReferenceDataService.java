package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.MeasurementUnit;
import com.company.erp.purchaseerp.model.ProductCategory;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.MeasurementUnitRepository;
import com.company.erp.purchaseerp.repository.ProductCategoryRepository;

import java.sql.SQLException;
import java.util.Locale;

public class ReferenceDataService {
    private final ProductCategoryRepository categoryRepository = new ProductCategoryRepository();
    private final MeasurementUnitRepository unitRepository = new MeasurementUnitRepository();

    public long createCategory(User user, String code, String name, int level,
                               ProductCategory parent)
            throws SQLException, ReferenceDataException {
        requireManager(user);
        if (level < 1 || level > 3) throw new ReferenceDataException("分類層級必須是 1～3");
        if (level == 1 && parent != null) throw new ReferenceDataException("大分類不能選擇上層分類");
        if (level > 1 && (parent == null || parent.getLevel() != level - 1)) {
            throw new ReferenceDataException(level == 2
                    ? "中分類必須選擇一個大分類" : "小分類必須選擇一個中分類");
        }
        return categoryRepository.insert(normalizeCode(code), requiredName(name), level,
                parent == null ? null : parent.getId());
    }

    public void updateCategory(User user, ProductCategory category, String name)
            throws SQLException, ReferenceDataException {
        requireManager(user); requireCategory(category);
        categoryRepository.update(category.getId(), requiredName(name));
    }

    public void changeCategoryStatus(User user, ProductCategory category, boolean active)
            throws SQLException, ReferenceDataException {
        requireManager(user); requireCategory(category);
        if (!active) {
            int children = categoryRepository.countActiveChildren(category.getId());
            if (children > 0) throw new ReferenceDataException("仍有 " + children + " 個啟用中的下層分類");
            int items = categoryRepository.countCatalogItems(category.getId());
            if (items > 0) throw new ReferenceDataException("仍有 " + items + " 個啟用品項使用此分類");
        }
        categoryRepository.updateActive(category.getId(), active);
    }

    public long createUnit(User user, String code, String name)
            throws SQLException, ReferenceDataException {
        requireManager(user);
        return unitRepository.insert(normalizeCode(code), requiredName(name));
    }

    public void updateUnit(User user, MeasurementUnit unit, String name)
            throws SQLException, ReferenceDataException {
        requireManager(user);
        if (unit == null) throw new ReferenceDataException("請選擇單位");
        unitRepository.update(unit.getId(), requiredName(name));
    }

    public void changeUnitStatus(User user, MeasurementUnit unit, boolean active)
            throws SQLException, ReferenceDataException {
        requireManager(user);
        if (unit == null) throw new ReferenceDataException("請選擇單位");
        if (!active) {
            int count = unitRepository.countCatalogItems(unit.getId());
            if (count > 0) throw new ReferenceDataException("仍有 " + count + " 個啟用品項使用此單位");
        }
        unitRepository.updateActive(unit.getId(), active);
    }

    private void requireManager(User user) throws ReferenceDataException {
        if (user == null || !user.isActive() || (!user.isAdmin() && !user.hasRole("PURCHASER"))) {
            throw new ReferenceDataException("只有系統管理員或採購人員可以維護商品基礎資料");
        }
    }

    private void requireCategory(ProductCategory category) throws ReferenceDataException {
        if (category == null) throw new ReferenceDataException("請選擇分類");
    }

    private String normalizeCode(String value) throws ReferenceDataException {
        String code = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9][A-Z0-9._-]{0,29}")) {
            throw new ReferenceDataException("代碼需為 1～30 字元，只能使用英文、數字、._-");
        }
        return code;
    }

    private String requiredName(String value) throws ReferenceDataException {
        String name = value == null ? "" : value.trim();
        if (name.isEmpty() || name.length() > 100) throw new ReferenceDataException("名稱需為 1～100 個字元");
        return name;
    }
}
