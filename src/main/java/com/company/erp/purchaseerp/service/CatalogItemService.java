package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.CatalogItem;
import com.company.erp.purchaseerp.model.Supplier;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.model.ProductType;
import com.company.erp.purchaseerp.model.ProductCategory;
import com.company.erp.purchaseerp.model.MeasurementUnit;
import com.company.erp.purchaseerp.repository.CatalogItemRepository;
import com.company.erp.purchaseerp.repository.SupplierRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.Locale;

public class CatalogItemService {
    public long createWithReferences(User user,String itemCode,String itemName,
            ProductType productType,ProductCategory one,ProductCategory two,ProductCategory three,
            String specification,MeasurementUnit purchaseUnit,MeasurementUnit conversionUnit,
            String priceText,String currencyCode,Supplier supplier,String remark)
            throws SQLException,CatalogItemManagementException {
        requireManager(user); validateReferences(productType,one,two,three,purchaseUnit,conversionUnit);
        return catalogItemRepository.insertWithReferences(normalizeCode(itemCode),requiredText(itemName,"品名",1,200),
                productType.getName(),optionalText(specification,"規格",500),purchaseUnit.getCode(),parsePrice(priceText),
                normalizeCurrency(currencyCode),validateSupplier(supplier),optionalText(remark,"備註",1000),
                productType.getId(),one.getId(),two.getId()==0?null:two.getId(),three.getId(),purchaseUnit.getId(),conversionUnit.getId());
    }

    public void updateWithReferences(User user,CatalogItem item,String itemName,
            ProductType productType,ProductCategory one,ProductCategory two,ProductCategory three,
            String specification,MeasurementUnit purchaseUnit,MeasurementUnit conversionUnit,
            String priceText,String currencyCode,Supplier supplier,String remark)
            throws SQLException,CatalogItemManagementException {
        requireManager(user);if(item==null)throw new CatalogItemManagementException("請選擇要修改的品項");
        validateReferences(productType,one,two,three,purchaseUnit,conversionUnit);
        catalogItemRepository.updateWithReferences(item.getId(),requiredText(itemName,"品名",1,200),productType.getName(),
                optionalText(specification,"規格",500),purchaseUnit.getCode(),parsePrice(priceText),normalizeCurrency(currencyCode),
                validateSupplier(supplier),optionalText(remark,"備註",1000),productType.getId(),one.getId(),two.getId()==0?null:two.getId(),
                three.getId(),purchaseUnit.getId(),conversionUnit.getId());
    }

    private void validateReferences(ProductType type,ProductCategory one,ProductCategory two,ProductCategory three,
                                    MeasurementUnit purchase,MeasurementUnit conversion)
            throws CatalogItemManagementException {
        if(type==null||!type.isActive())throw new CatalogItemManagementException("請選擇有效的品項類型");
        if(one==null||one.getLevel()!=1||!one.isActive())throw new CatalogItemManagementException("請選擇有效的大分類");
        if(two==null||two.getLevel()!=2||!two.isActive())throw new CatalogItemManagementException("請選擇有效的中分類或未細分");
        if(three==null||three.getLevel()!=3||!three.isActive())throw new CatalogItemManagementException("請選擇有效的小分類");
        if(purchase==null||!purchase.isActive())throw new CatalogItemManagementException("請選擇有效的採購單位");
        if(conversion==null||!conversion.isActive())throw new CatalogItemManagementException("請選擇有效的轉換單位");
    }

    private static final BigDecimal MAX_MONEY =
            new BigDecimal("9999999999999.99");

    private final CatalogItemRepository catalogItemRepository =
            new CatalogItemRepository();

    private final SupplierRepository supplierRepository =
            new SupplierRepository();

    public long create(
            User user,
            String itemCode,
            String itemName,
            String category,
            String specification,
            String unit,
            String priceText,
            String currencyCode,
            Supplier supplier,
            String remark
    ) throws SQLException, CatalogItemManagementException {

        requireManager(user);

        String normalizedCode = normalizeCode(itemCode);

        return catalogItemRepository.insert(
                normalizedCode,
                requiredText(itemName, "品名", 1, 200),
                optionalText(category, "分類", 100),
                optionalText(specification, "規格", 500),
                requiredText(unit, "單位", 1, 30),
                parsePrice(priceText),
                normalizeCurrency(currencyCode),
                validateSupplier(supplier),
                optionalText(remark, "備註", 1000)
        );
    }

    public void update(
            User user,
            CatalogItem item,
            String itemName,
            String category,
            String specification,
            String unit,
            String priceText,
            String currencyCode,
            Supplier supplier,
            String remark
    ) throws SQLException, CatalogItemManagementException {

        requireManager(user);

        if (item == null) {
            throw new CatalogItemManagementException("請選擇要修改的品項");
        }

        catalogItemRepository.update(
                item.getId(),
                requiredText(itemName, "品名", 1, 200),
                optionalText(category, "分類", 100),
                optionalText(specification, "規格", 500),
                requiredText(unit, "單位", 1, 30),
                parsePrice(priceText),
                normalizeCurrency(currencyCode),
                validateSupplier(supplier),
                optionalText(remark, "備註", 1000)
        );
    }

    public void changeActiveStatus(
            User user,
            CatalogItem item,
            boolean active
    ) throws SQLException, CatalogItemManagementException {
        requireManager(user);

        if (item == null) {
            throw new CatalogItemManagementException("請選擇要操作的品項");
        }

        catalogItemRepository.updateActiveStatus(item.getId(), active);
    }

    private void requireManager(User user)
            throws CatalogItemManagementException {
        if (user == null || !user.isActive()
                || (!user.isAdmin() && !user.hasRole("PURCHASER"))) {
            throw new CatalogItemManagementException(
                    "只有採購人員或系統管理員可以維護品項"
            );
        }
    }

    private String normalizeCode(String value)
            throws CatalogItemManagementException {
        String code = value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);

        if (!code.matches("[A-Z0-9][A-Z0-9._-]{1,49}")) {
            throw new CatalogItemManagementException(
                    "品項代碼需為 2～50 字元，只能包含英文、數字、._-"
            );
        }
        return code;
    }

    private BigDecimal parsePrice(String value)
            throws CatalogItemManagementException {
        try {
            BigDecimal price = new BigDecimal(
                    value == null ? "" : value.trim()
            );

            if (price.compareTo(BigDecimal.ZERO) < 0
                    || price.compareTo(MAX_MONEY) > 0) {
                throw new CatalogItemManagementException(
                        "參考價格必須介於 0 與系統金額上限之間"
                );
            }

            if (price.stripTrailingZeros().scale() > 2) {
                throw new CatalogItemManagementException(
                        "參考價格最多只能有 2 位小數"
                );
            }

            return price.setScale(2, RoundingMode.UNNECESSARY);

        } catch (NumberFormatException exception) {
            throw new CatalogItemManagementException("參考價格必須是有效數字");
        }
    }

    private String normalizeCurrency(String value)
            throws CatalogItemManagementException {
        String currency = value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);

        if (!currency.matches("[A-Z]{3}")) {
            throw new CatalogItemManagementException(
                    "幣別必須是 3 個英文字母，例如 TWD"
            );
        }
        return currency;
    }

    private Long validateSupplier(Supplier supplier)
            throws SQLException, CatalogItemManagementException {
        if (supplier == null) {
            return null;
        }

        boolean valid = supplierRepository.findAllActive()
                .stream()
                .anyMatch(current -> current.getId() == supplier.getId());

        if (!valid) {
            throw new CatalogItemManagementException("請選擇有效的供應商");
        }
        return supplier.getId();
    }

    private String requiredText(
            String value,
            String fieldName,
            int min,
            int max
    ) throws CatalogItemManagementException {
        String text = value == null ? "" : value.trim();

        if (text.length() < min || text.length() > max) {
            throw new CatalogItemManagementException(
                    fieldName + "長度需為 " + min + "～" + max + " 個字元"
            );
        }
        rejectControls(text, fieldName);
        return text;
    }

    private String optionalText(String value, String fieldName, int max)
            throws CatalogItemManagementException {
        if (value == null || value.isBlank()) {
            return null;
        }

        String text = value.trim();
        if (text.length() > max) {
            throw new CatalogItemManagementException(
                    fieldName + "最多 " + max + " 個字元"
            );
        }
        rejectControls(text, fieldName);
        return text;
    }

    private void rejectControls(String value, String fieldName)
            throws CatalogItemManagementException {
        boolean invalid = value.chars().anyMatch(character ->
                Character.isISOControl(character)
                        && character != '\n'
                        && character != '\r'
                        && character != '\t'
        );

        if (invalid) {
            throw new CatalogItemManagementException(
                    fieldName + "包含不允許的控制字元"
            );
        }
    }
}
