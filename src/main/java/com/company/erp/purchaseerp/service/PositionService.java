package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.Position;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.PositionRepository;

import java.sql.SQLException;
import java.util.Locale;

public class PositionService {

    private final PositionRepository positionRepository =
            new PositionRepository();

    public void createPosition(
            User administrator,
            String code,
            String name,
            String levelOrderText
    ) throws SQLException, PositionManagementException {

        requireAdministrator(administrator);

        String normalizedCode = code == null
                ? ""
                : code.trim().toUpperCase(Locale.ROOT);

        if (!normalizedCode.matches(
                "[A-Z][A-Z0-9_-]{1,29}"
        )) {
            throw new PositionManagementException(
                    "職稱代碼需為 2～30 字元，以英文字母開頭，只能包含英文、數字、_、-"
            );
        }

        String normalizedName = normalizeAndValidateName(name);
        int levelOrder = parseAndValidateLevelOrder(levelOrderText);

        positionRepository.insert(
                normalizedCode,
                normalizedName,
                levelOrder
        );
    }

    public void updatePosition(
            User administrator,
            Position position,
            String name,
            String levelOrderText
    ) throws SQLException, PositionManagementException {

        requireAdministrator(administrator);

        if (position == null) {
            throw new PositionManagementException(
                    "請選擇要修改的職稱"
            );
        }

        positionRepository.update(
                position.getId(),
                normalizeAndValidateName(name),
                parseAndValidateLevelOrder(levelOrderText)
        );
    }

    public void changePositionActiveStatus(
            User administrator,
            Position position,
            boolean active
    ) throws SQLException, PositionManagementException {

        requireAdministrator(administrator);

        if (position == null) {
            throw new PositionManagementException(
                    "請選擇要操作的職稱"
            );
        }

        if (!active) {
            int activeUserCount =
                    positionRepository.countActiveUsers(
                            position.getId()
                    );

            if (activeUserCount > 0) {
                throw new PositionManagementException(
                        "此職稱仍有 " + activeUserCount
                                + " 位啟用中的使用者，請先調整人員職稱或停用帳號"
                );
            }
        }

        positionRepository.updateActiveStatus(
                position.getId(),
                active
        );
    }

    private String normalizeAndValidateName(String name)
            throws PositionManagementException {
        String normalizedName = name == null ? "" : name.trim();

        if (normalizedName.length() < 2
                || normalizedName.length() > 100) {
            throw new PositionManagementException(
                    "職稱名稱需為 2～100 個字元"
            );
        }

        if (normalizedName.chars().anyMatch(
                Character::isISOControl
        )) {
            throw new PositionManagementException(
                    "職稱名稱含有不允許的控制字元"
            );
        }

        return normalizedName;
    }

    private int parseAndValidateLevelOrder(String text)
            throws PositionManagementException {
        try {
            int levelOrder = Integer.parseInt(
                    text == null ? "" : text.trim()
            );

            if (levelOrder < 1 || levelOrder > 9999) {
                throw new PositionManagementException(
                        "職級順序需為 1～9999 的整數"
                );
            }

            return levelOrder;

        } catch (NumberFormatException exception) {
            throw new PositionManagementException(
                    "職級順序需為 1～9999 的整數"
            );
        }
    }

    private void requireAdministrator(User user)
            throws PositionManagementException {
        if (user == null || !user.isActive() || !user.isAdmin()) {
            throw new PositionManagementException(
                    "只有系統管理員可以管理職稱"
            );
        }
    }
}
