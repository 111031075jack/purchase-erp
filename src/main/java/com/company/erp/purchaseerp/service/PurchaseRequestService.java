package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.CreatedPurchaseRequest;
import com.company.erp.purchaseerp.model.CatalogItem;
import com.company.erp.purchaseerp.model.PurchaseRequestItemDraft;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.PurchaseRequestRepository;
import com.company.erp.purchaseerp.repository.CatalogItemRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PurchaseRequestService {

    private static final int MAX_ITEMS = 100;

    private static final BigDecimal MAX_QUANTITY =
            new BigDecimal("999999999999.999");

    private static final BigDecimal MAX_MONEY =
            new BigDecimal("9999999999999.99");

    private final PurchaseRequestRepository purchaseRequestRepository =
            new PurchaseRequestRepository();

    private final CatalogItemRepository catalogItemRepository =
            new CatalogItemRepository();

    public CreatedPurchaseRequest createDraft(
            User requester,
            LocalDate neededByDate,
            String purpose,
            String remark,
            String currencyCode,
            List<PurchaseRequestItemDraft> items
    ) throws SQLException, PurchaseRequestValidationException {

        requireRequester(requester);

        LocalDate requestDate = LocalDate.now();

        if (neededByDate != null
                && neededByDate.isBefore(requestDate)) {
            throw new PurchaseRequestValidationException(
                    "需求日期不能早於請購日期"
            );
        }

        String normalizedPurpose = requireText(
                purpose,
                "請輸入請購用途",
                2,
                500
        );

        String normalizedRemark = optionalText(
                remark,
                "請購備註",
                1000
        );

        String normalizedCurrency = normalizeCurrency(currencyCode);
        List<PurchaseRequestItemDraft> normalizedItems =
                validateAndNormalizeItems(
                        items,
                        normalizedCurrency
                );

        return purchaseRequestRepository.createDraft(
                requester,
                requestDate,
                neededByDate,
                normalizedPurpose,
                normalizedRemark,
                normalizedCurrency,
                normalizedItems
        );
    }

    public void updateRejected(long requestId, User requester, LocalDate neededByDate,
                               String purpose, String remark, String currencyCode,
                               List<PurchaseRequestItemDraft> items)
            throws SQLException, PurchaseRequestValidationException {
        requireRequester(requester);
        if (neededByDate != null && neededByDate.isBefore(LocalDate.now())) {
            throw new PurchaseRequestValidationException("需求日期不能早於今天");
        }
        String normalizedPurpose = requireText(purpose, "請輸入請購用途", 2, 500);
        String normalizedRemark = optionalText(remark, "請購備註", 1000);
        String normalizedCurrency = normalizeCurrency(currencyCode);
        List<PurchaseRequestItemDraft> normalizedItems = validateAndNormalizeItems(items, normalizedCurrency);
        purchaseRequestRepository.updateRejected(requestId, requester, neededByDate,
                normalizedPurpose, normalizedRemark, normalizedCurrency, normalizedItems);
    }

    private void requireRequester(User user)
            throws PurchaseRequestValidationException {
        if (user == null || !user.isActive()) {
            throw new PurchaseRequestValidationException(
                    "目前沒有有效的登入使用者"
            );
        }

        if (!user.hasRole("REQUESTER") && !user.isAdmin()) {
            throw new PurchaseRequestValidationException(
                    "只有請購人員或系統管理員可以建立請購單"
            );
        }
    }

    private List<PurchaseRequestItemDraft> validateAndNormalizeItems(
            List<PurchaseRequestItemDraft> items,
            String currencyCode
    ) throws PurchaseRequestValidationException, SQLException {

        if (items == null || items.isEmpty()) {
            throw new PurchaseRequestValidationException(
                    "請購單至少需要一筆品項"
            );
        }

        if (items.size() > MAX_ITEMS) {
            throw new PurchaseRequestValidationException(
                    "一張請購單最多只能有 " + MAX_ITEMS + " 筆品項"
            );
        }

        List<PurchaseRequestItemDraft> normalizedItems =
                new ArrayList<>();

        BigDecimal total = BigDecimal.ZERO;

        for (int index = 0; index < items.size(); index++) {
            int lineNo = index + 1;
            PurchaseRequestItemDraft item = items.get(index);

            if (item == null) {
                throw lineError(lineNo, "品項資料不存在");
            }

            if (item.getCatalogItemId() == null
                    || item.getCatalogItemId() <= 0) {
                throw lineError(lineNo, "請從品項主檔選擇品項");
            }

            CatalogItem catalogItem = catalogItemRepository
                    .findById(item.getCatalogItemId())
                    .orElseThrow(() ->
                            lineError(lineNo, "找不到品項主檔資料")
                    );

            if (!catalogItem.isActive()) {
                throw lineError(lineNo, "此品項已停用");
            }

            if (!currencyCode.equals(catalogItem.getCurrencyCode())) {
                throw lineError(
                        lineNo,
                        "品項幣別為 " + catalogItem.getCurrencyCode()
                                + "，與請購單幣別 " + currencyCode + " 不同"
                );
            }

            String itemName = catalogItem.getItemName();
            String specification = catalogItem.getSpecification();

            BigDecimal quantity = validateQuantity(
                    item.getQuantity(),
                    lineNo
            );

            String unit = catalogItem.getUnit();
            BigDecimal unitPrice = validateUnitPrice(
                    catalogItem.getReferenceUnitPrice(),
                    lineNo
            );
            String supplier = catalogItem.getDefaultSupplierName();

            String itemRemark = optionalText(
                    item.getRemark(),
                    "明細備註",
                    500,
                    lineNo
            );

            BigDecimal amount = quantity
                    .multiply(unitPrice)
                    .setScale(2, RoundingMode.HALF_UP);

            if (amount.compareTo(MAX_MONEY) > 0) {
                throw lineError(lineNo, "預估金額超過系統上限");
            }

            total = total.add(amount);

            if (total.compareTo(MAX_MONEY) > 0) {
                throw new PurchaseRequestValidationException(
                        "請購單預估總額超過系統上限"
                );
            }

            normalizedItems.add(
                    new PurchaseRequestItemDraft(
                            catalogItem.getId(),
                            catalogItem.getItemCode(),
                            itemName,
                            specification,
                            quantity,
                            unit,
                            unitPrice,
                            supplier,
                            itemRemark
                    )
            );
        }

        return List.copyOf(normalizedItems);
    }

    private BigDecimal validateQuantity(
            BigDecimal quantity,
            int lineNo
    ) throws PurchaseRequestValidationException {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw lineError(lineNo, "數量必須大於 0");
        }

        BigDecimal normalized = quantity.stripTrailingZeros();

        if (normalized.scale() > 3) {
            throw lineError(lineNo, "數量最多只能有 3 位小數");
        }

        if (quantity.compareTo(MAX_QUANTITY) > 0) {
            throw lineError(lineNo, "數量超過系統上限");
        }

        return quantity;
    }

    private BigDecimal validateUnitPrice(
            BigDecimal unitPrice,
            int lineNo
    ) throws PurchaseRequestValidationException {
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw lineError(lineNo, "預估單價不能小於 0");
        }

        BigDecimal normalized = unitPrice.stripTrailingZeros();

        if (normalized.scale() > 2) {
            throw lineError(lineNo, "預估單價最多只能有 2 位小數");
        }

        if (unitPrice.compareTo(MAX_MONEY) > 0) {
            throw lineError(lineNo, "預估單價超過系統上限");
        }

        return unitPrice.setScale(2, RoundingMode.UNNECESSARY);
    }

    private String normalizeCurrency(String currencyCode)
            throws PurchaseRequestValidationException {
        String normalized = currencyCode == null
                ? "TWD"
                : currencyCode.trim().toUpperCase(Locale.ROOT);

        if (!normalized.matches("[A-Z]{3}")) {
            throw new PurchaseRequestValidationException(
                    "幣別代碼必須是 3 個英文字母，例如 TWD"
            );
        }

        return normalized;
    }

    private String requireText(
            String value,
            String emptyMessage,
            int minLength,
            int maxLength
    ) throws PurchaseRequestValidationException {
        return requireText(
                value,
                emptyMessage,
                minLength,
                maxLength,
                null
        );
    }

    private String requireText(
            String value,
            String emptyMessage,
            int minLength,
            int maxLength,
            Integer lineNo
    ) throws PurchaseRequestValidationException {
        String normalized = value == null ? "" : value.trim();

        if (normalized.isEmpty()) {
            if (lineNo == null) {
                throw new PurchaseRequestValidationException(emptyMessage);
            }
            throw lineError(lineNo, emptyMessage);
        }

        if (normalized.length() < minLength
                || normalized.length() > maxLength) {
            String message = "長度需為 " + minLength
                    + "～" + maxLength + " 個字元";

            if (lineNo == null) {
                throw new PurchaseRequestValidationException(message);
            }
            throw lineError(lineNo, message);
        }

        rejectControlCharacters(normalized, lineNo);
        return normalized;
    }

    private String optionalText(
            String value,
            String fieldName,
            int maxLength
    ) throws PurchaseRequestValidationException {
        return optionalText(value, fieldName, maxLength, null);
    }

    private String optionalText(
            String value,
            String fieldName,
            int maxLength,
            Integer lineNo
    ) throws PurchaseRequestValidationException {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();

        if (normalized.length() > maxLength) {
            String message = fieldName + "最多 " + maxLength + " 個字元";

            if (lineNo == null) {
                throw new PurchaseRequestValidationException(message);
            }
            throw lineError(lineNo, message);
        }

        rejectControlCharacters(normalized, lineNo);
        return normalized;
    }

    private void rejectControlCharacters(
            String value,
            Integer lineNo
    ) throws PurchaseRequestValidationException {
        boolean containsInvalidControlCharacter = value.chars()
                .anyMatch(character ->
                        Character.isISOControl(character)
                                && character != '\n'
                                && character != '\r'
                                && character != '\t'
                );

        if (containsInvalidControlCharacter) {
            if (lineNo == null) {
                throw new PurchaseRequestValidationException(
                        "內容包含不允許的控制字元"
                );
            }
            throw lineError(lineNo, "內容包含不允許的控制字元");
        }
    }

    private PurchaseRequestValidationException lineError(
            int lineNo,
            String message
    ) {
        return new PurchaseRequestValidationException(
                "第 " + lineNo + " 筆品項：" + message
        );
    }
}
