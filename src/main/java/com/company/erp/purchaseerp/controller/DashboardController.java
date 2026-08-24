package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.WindowManager;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.stream.Collectors;

public class DashboardController {
    @FXML private Label welcomeLabel;
    @FXML private Label accountInfoLabel;
    @FXML private Label messageLabel;
    @FXML private Button newRequestButton;
    @FXML private Button organizationButton;
    @FXML private Button userManagementButton;
    @FXML private Button catalogButton;
    @FXML private Button catalogReferenceButton;
    @FXML private Button supplierButton;
    @FXML private TitledPane masterDataGroup;
    @FXML private TitledPane reviewGroup;
    @FXML private TitledPane issueGroup;
    @FXML private TitledPane purchaseGroup, inventoryGroup, materialGroup;
    @FXML private TitledPane receiptGroup;
    private static String lastExpandedGroup = "purchase";
    private User currentUser;

    @FXML private void initialize() {
        currentUser = UserSession.requireCurrentUser();
        welcomeLabel.setText(currentUser.getDisplayName() + "，歡迎回來");
        String roles = currentUser.getRoles().stream().sorted().collect(Collectors.joining("、"));
        accountInfoLabel.setText(currentUser.getDepartmentName() + "／" + currentUser.getPositionName()
                + "　帳號：" + currentUser.getUsername() + "　角色：" + roles);
        boolean admin = currentUser.isAdmin();
        setAvailable(newRequestButton, admin || currentUser.hasRole("REQUESTER"));
        setEnabled(organizationButton, admin);
        setEnabled(userManagementButton, admin);
        boolean masterDataMaintainer = admin || currentUser.hasRole("PURCHASER");
        setEnabled(catalogButton, masterDataMaintainer);
        setEnabled(catalogReferenceButton, masterDataMaintainer);
        setEnabled(supplierButton, masterDataMaintainer);
        masterDataGroup.setVisible(true);
        masterDataGroup.setManaged(true);
        boolean reviewer = admin || currentUser.hasRole("APPROVER") || currentUser.hasRole("PURCHASER");
        reviewGroup.setVisible(reviewer);
        reviewGroup.setManaged(reviewer);
        boolean warehouseOperator = admin || currentUser.hasRole("WAREHOUSE");
        issueGroup.setVisible(warehouseOperator);
        issueGroup.setManaged(warehouseOperator);
        receiptGroup.setVisible(warehouseOperator);
        receiptGroup.setManaged(warehouseOperator);
        configureNavigationGroups();
    }

    private void configureNavigationGroups() {
        java.util.Map<String,TitledPane> groups = new java.util.LinkedHashMap<>();
        groups.put("purchase", purchaseGroup); groups.put("review", reviewGroup);
        groups.put("receipt", receiptGroup); groups.put("inventory", inventoryGroup); groups.put("material", materialGroup);
        groups.put("issue", issueGroup); groups.put("master", masterDataGroup);
        groups.values().forEach(pane -> pane.setExpanded(false));
        groups.forEach((key,pane) -> pane.expandedProperty().addListener((o,wasOpen,isOpen) -> {
            if (!isOpen) return;
            lastExpandedGroup = key;
            groups.values().stream().filter(other -> other != pane).forEach(other -> other.setExpanded(false));
        }));
        TitledPane selected = groups.getOrDefault(lastExpandedGroup, purchaseGroup);
        if (!selected.isVisible() || !selected.isManaged()) selected = purchaseGroup;
        selected.setExpanded(true);
    }

    private void setAvailable(Button button, boolean available) {
        button.setVisible(available); button.setManaged(available);
    }

    private void setEnabled(Button button, boolean enabled) {
        button.setVisible(true);
        button.setManaged(true);
        button.setDisable(!enabled);
    }

    @FXML private void onOrganizationClick() { navigate("hello-view.fxml", "組織與職稱管理"); }
    @FXML private void onUserManagementClick() { navigate("user-management-view.fxml", "使用者管理"); }
    @FXML private void onCatalogClick() { navigate("catalog-management-view.fxml", "品項主檔"); }
    @FXML private void onCatalogReferenceClick() { navigate("catalog-reference-view.fxml", "品項類型／分類／單位"); }
    @FXML private void onSupplierClick() { navigate("supplier-management-view.fxml", "供應商主檔"); }
    @FXML private void onInventoryBalanceClick() { showInventorySection(0, "庫存查詢"); }
    @FXML private void onInventoryTransactionsClick() { showInventorySection(1, "庫存異動紀錄"); }
    @FXML private void onWarehouseClick() { showInventorySection(2, "倉庫主檔"); }
    @FXML private void onOpeningBalanceClick() { showInventorySection(3, "期初庫存匯入"); }
    @FXML private void onNewMaterialRequestClick() { navigate("material-request-form-view.fxml", "建立領料單"); }
    @FXML private void onMyMaterialRequestsClick() { showMaterialRequests(MaterialRequestListMode.MY); }
    @FXML private void onRejectedMaterialRequestsClick() { showMaterialRequests(MaterialRequestListMode.REJECTED); }
    @FXML private void onAllMaterialRequestsClick() { showMaterialRequests(MaterialRequestListMode.QUERY); }
    @FXML private void onPendingIssuesClick() { showMaterialIssues(MaterialIssueListMode.PENDING); }
    @FXML private void onIssuingClick() { showMaterialIssues(MaterialIssueListMode.ISSUING); }
    @FXML private void onCompletedIssuesClick() { showMaterialIssues(MaterialIssueListMode.COMPLETED); }
    @FXML private void onIssueTransactionsClick() { showIssueTransactions(); }
    @FXML private void onPendingReceiptsClick() { navigate("purchase-receipt-list-view.fxml", "待驗收入庫"); }
    @FXML private void onReceiptExceptionsClick() { navigate("purchase-receipt-exception-view.fxml", "驗收異常清單"); }
    @FXML private void onPurchaseReceiptTransactionsClick() { showPurchaseReceiptTransactions(); }
    @FXML private void onNewRequestClick() {
        if (!currentUser.isAdmin() && !currentUser.hasRole("REQUESTER")) {
            messageLabel.setText("你沒有建立請購單的權限");
            return;
        }
        navigate("purchase-request-form-view.fxml", "新增請購單");
    }
    @FXML private void onAllRequestsClick() { showRequestList(PurchaseRequestListMode.QUERY); }
    @FXML private void onDraftRequestsClick() { showRequestList(PurchaseRequestListMode.DRAFT); }
    @FXML private void onRejectedRequestsClick() { showRequestList(PurchaseRequestListMode.REJECTED); }
    @FXML private void onSubmittedRequestsClick() { showRequestList(PurchaseRequestListMode.SUBMITTED); }
    @FXML private void onApprovalRequestsClick() { showRequestList(PurchaseRequestListMode.APPROVAL); }
    @FXML private void onApprovedRequestsClick() { showRequestList(PurchaseRequestListMode.APPROVED); }
    @FXML private void onPurchasingRequestsClick() { showRequestList(PurchaseRequestListMode.PURCHASING); }
    @FXML private void onCompletedRequestsClick() { showRequestList(PurchaseRequestListMode.COMPLETED); }
    @FXML private void onRequestManagementClick() { showRequestList(PurchaseRequestListMode.MANAGEMENT); }
    @FXML private void onReviewCenterClick() { showRequestList(PurchaseRequestListMode.REVIEW_CENTER); }

    private void showRequestList(PurchaseRequestListMode mode) {
        try {
            FXMLLoader loader = loader("purchase-request-list-view.fxml");
            Parent root = loader.load();
            ((PurchaseRequestListController) loader.getController()).applyMode(mode);
            replaceRoot(root, mode.getTitle());
        } catch (IOException e) { showNavigationError("無法開啟請購單清單", e); }
    }

    private void showInventorySection(int index, String title) {
        try {
            FXMLLoader loader = loader("inventory-management-view.fxml");
            Parent root = loader.load();
            ((InventoryManagementController) loader.getController()).selectSection(index);
            replaceRoot(root, title);
        } catch (IOException e) { showNavigationError("無法開啟「" + title + "」", e); }
    }

    private void showMaterialRequests(MaterialRequestListMode mode) {
        try {
            FXMLLoader loader = loader("material-request-list-view.fxml");
            Parent root = loader.load();
            ((MaterialRequestListController) loader.getController()).configure(mode);
            replaceRoot(root, mode.getTitle());
        } catch (IOException e) { showNavigationError("無法開啟領料單清單", e); }
    }

    private void showMaterialIssues(MaterialIssueListMode mode) {
        try {
            FXMLLoader loader = loader("material-issue-list-view.fxml");
            Parent root = loader.load();
            ((MaterialIssueListController) loader.getController()).configure(mode);
            replaceRoot(root, mode.getTitle());
        } catch (IOException e) { showNavigationError("無法開啟發料管理", e); }
    }

    private void showIssueTransactions() {
        try {
            FXMLLoader loader = loader("inventory-management-view.fxml");
            Parent root = loader.load();
            ((InventoryManagementController) loader.getController()).showMaterialIssueTransactions();
            replaceRoot(root, "發料紀錄");
        } catch (IOException e) { showNavigationError("無法開啟發料紀錄", e); }
    }

    private void showPurchaseReceiptTransactions() {
        try {
            FXMLLoader loader = loader("inventory-management-view.fxml");
            Parent root = loader.load();
            ((InventoryManagementController) loader.getController()).showPurchaseReceiptTransactions();
            replaceRoot(root, "採購入庫紀錄");
        } catch (IOException e) { showNavigationError("無法開啟採購入庫紀錄", e); }
    }

    private void navigate(String fileName, String title) {
        try { replaceRoot(loader(fileName).load(), title); }
        catch (IOException e) { showNavigationError("無法開啟「" + title + "」", e); }
    }

    private FXMLLoader loader(String fileName) {
        return new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/" + fileName));
    }

    private void replaceRoot(Parent root, String title) {
        Scene scene = welcomeLabel.getScene(); scene.setRoot(root);
        ((Stage) scene.getWindow()).setTitle("請採管理系統－" + title);
    }

    private void showNavigationError(String message, Exception e) {
        messageLabel.setText(message); e.printStackTrace();
    }

    @FXML private void onLogoutClick() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "確定要登出目前帳號嗎？", ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("登出確認"); alert.setHeaderText(null);
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        UserSession.logout();
        try {
            Parent root = loader("login-view.fxml").load();
            Scene scene = welcomeLabel.getScene(); scene.setRoot(root);
            Stage stage = (Stage) scene.getWindow(); stage.setTitle("請採管理系統－登入");
            WindowManager.showLoginWindow(stage);
        } catch (IOException e) { showNavigationError("無法返回登入畫面", e); }
    }

    @FXML private void onSystemSelectorClick() {
        try {
            Parent root = loader("system-selector-view.fxml").load();
            Scene scene = welcomeLabel.getScene();
            scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("公司系統入口");
            WindowManager.showWorkspaceWindow((Stage) scene.getWindow());
        } catch (IOException e) {
            showNavigationError("無法返回系統選單", e);
        }
    }

    @FXML private void onExitClick() { Platform.exit(); }
}
