package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.*;
import com.company.erp.purchaseerp.repository.InventoryRepository;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.*;
import javafx.fxml.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.io.File;
import javafx.stage.FileChooser;
import com.company.erp.purchaseerp.service.OpeningBalanceImportService;

public class InventoryManagementController {
 @FXML private TabPane tabPane;@FXML private Tab balanceTab,transactionTab,warehouseTab,openingTab;
 @FXML private TextField balanceSearchField,transactionSearchField,warehouseCodeField,warehouseNameField;
 @FXML private Label balanceCountLabel,transactionCountLabel,messageLabel;@FXML private HBox warehouseCreateBox;
 @FXML private TableView<InventoryBalance> balanceTable;@FXML private TableColumn<InventoryBalance,String> balanceWarehouseColumn,balanceCodeColumn,balanceNameColumn,balanceSpecColumn,balanceUnitColumn,balanceQtyColumn;
 @FXML private TableView<InventoryTransaction> transactionTable;@FXML private TableColumn<InventoryTransaction,String> transactionTimeColumn,transactionWarehouseColumn,transactionCodeColumn,transactionNameColumn,transactionTypeColumn,transactionChangeColumn,transactionAfterColumn,transactionReferenceColumn,transactionOperatorColumn;
 @FXML private TableView<Warehouse> warehouseTable;@FXML private TableColumn<Warehouse,String> warehouseCodeColumn,warehouseNameColumn,warehouseActiveColumn;@FXML private TableColumn<Warehouse,Void> warehouseActionColumn;
 @FXML private TextField openingFileField;@FXML private Button selectOpeningFileButton,importOpeningButton;@FXML private Label openingCountLabel;
 @FXML private TableView<OpeningBalanceRow> openingTable;@FXML private TableColumn<OpeningBalanceRow,String> openingRowColumn,openingWarehouseColumn,openingItemColumn,openingQtyColumn,openingRemarkColumn,openingStatusColumn;
 private final InventoryRepository repository=new InventoryRepository();private User currentUser;
 private final OpeningBalanceImportService openingService=new OpeningBalanceImportService();private File openingFile;
 @FXML private void initialize(){currentUser=UserSession.requireCurrentUser();configureTables();warehouseCreateBox.setVisible(currentUser.isAdmin());warehouseCreateBox.setManaged(currentUser.isAdmin());warehouseActionColumn.setVisible(currentUser.isAdmin());selectOpeningFileButton.setDisable(!currentUser.isAdmin());importOpeningButton.setDisable(!currentUser.isAdmin());loadAll();}
 public void selectSection(int index){tabPane.getSelectionModel().select(Math.max(0,Math.min(index,3)));}
 public void showMaterialIssueTransactions(){tabPane.getSelectionModel().select(1);transactionSearchField.setText("MATERIAL_ISSUE");loadTransactions();}
 public void showPurchaseReceiptTransactions(){tabPane.getSelectionModel().select(1);transactionSearchField.setText("PURCHASE_RECEIPT");loadTransactions();}
 private void configureTables(){
  balanceWarehouseColumn.setCellValueFactory(d->text(d.getValue().getWarehouseCode()+" - "+d.getValue().getWarehouseName()));balanceCodeColumn.setCellValueFactory(d->text(d.getValue().getItemCode()));balanceNameColumn.setCellValueFactory(d->text(d.getValue().getItemName()));balanceSpecColumn.setCellValueFactory(d->text(d.getValue().getSpecification()));balanceUnitColumn.setCellValueFactory(d->text(d.getValue().getUnit()));balanceQtyColumn.setCellValueFactory(d->text(d.getValue().getQuantityOnHand().stripTrailingZeros().toPlainString()));
  DateTimeFormatter f=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");transactionTimeColumn.setCellValueFactory(d->text(f.format(d.getValue().getTransactionAt())));transactionWarehouseColumn.setCellValueFactory(d->text(d.getValue().getWarehouseName()));transactionCodeColumn.setCellValueFactory(d->text(d.getValue().getItemCode()));transactionNameColumn.setCellValueFactory(d->text(d.getValue().getItemName()));transactionTypeColumn.setCellValueFactory(d->text(typeName(d.getValue().getTransactionType())));transactionChangeColumn.setCellValueFactory(d->text(d.getValue().getQuantityChange().stripTrailingZeros().toPlainString()));transactionAfterColumn.setCellValueFactory(d->text(d.getValue().getQuantityAfter().stripTrailingZeros().toPlainString()));transactionReferenceColumn.setCellValueFactory(d->text(d.getValue().getReferenceNo()));transactionOperatorColumn.setCellValueFactory(d->text(d.getValue().getOperatedByDisplayName()));
  warehouseCodeColumn.setCellValueFactory(d->text(d.getValue().getCode()));warehouseNameColumn.setCellValueFactory(d->text(d.getValue().getName()));warehouseActiveColumn.setCellValueFactory(d->text(d.getValue().isActive()?"啟用":"停用"));warehouseActionColumn.setCellFactory(c->new TableCell<>(){private final Button button=new Button();{button.setOnAction(e->{Warehouse w=getTableView().getItems().get(getIndex());try{repository.changeWarehouseStatus(w.getId(),!w.isActive());loadWarehouses();}catch(SQLException ex){error("更新倉庫狀態失敗");ex.printStackTrace();}});}@Override protected void updateItem(Void v,boolean empty){super.updateItem(v,empty);if(empty||getIndex()>=getTableView().getItems().size()){setGraphic(null);return;}Warehouse w=getTableView().getItems().get(getIndex());button.setText(w.isActive()?"停用":"啟用");setGraphic(button);}});
  openingRowColumn.setCellValueFactory(d->text(String.valueOf(d.getValue().getRowNumber())));openingWarehouseColumn.setCellValueFactory(d->text(d.getValue().getWarehouseCode()));openingItemColumn.setCellValueFactory(d->text(d.getValue().getItemCode()));openingQtyColumn.setCellValueFactory(d->text(d.getValue().getQuantity()==null?"":d.getValue().getQuantity().toPlainString()));openingRemarkColumn.setCellValueFactory(d->text(d.getValue().getRemark()));openingStatusColumn.setCellValueFactory(d->text(d.getValue().isValid()?"可匯入":d.getValue().getValidationMessage()));
 }
 private ReadOnlyStringWrapper text(String v){return new ReadOnlyStringWrapper(v==null?"":v);}private String typeName(String t){return switch(t){case"PURCHASE_RECEIPT"->"採購入庫";case"MATERIAL_ISSUE"->"發料出庫";case"RETURN_IN"->"退回入庫";case"SUPPLIER_RETURN"->"退貨出庫";case"STOCK_ADJUSTMENT"->"盤點調整";default->t;};}
 @FXML private void onSearchBalance(){loadBalances();}@FXML private void onSearchTransactions(){loadTransactions();}
 @FXML private void onCreateWarehouse(){try{repository.createWarehouse(warehouseCodeField.getText(),warehouseNameField.getText());warehouseCodeField.clear();warehouseNameField.clear();loadWarehouses();success("倉庫新增成功");}catch(IllegalArgumentException e){error(e.getMessage());}catch(SQLException e){error(e.getErrorCode()==1062?"倉庫代碼已存在":"新增倉庫失敗");e.printStackTrace();}}
 @FXML private void onSelectOpeningFile(){FileChooser chooser=new FileChooser();chooser.setTitle("選擇期初庫存 Excel");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel 活頁簿","*.xlsx","*.xls"));File selected=chooser.showOpenDialog(tabPane.getScene().getWindow());if(selected==null)return;openingFile=selected;importOpeningButton.setDisable(false);openingFileField.setText(selected.getAbsolutePath());try{List<OpeningBalanceRow> rows=openingService.preview(selected);openingTable.getItems().setAll(rows);long errors=rows.stream().filter(r->!r.isValid()).count();openingCountLabel.setText("共 "+rows.size()+" 筆，錯誤 "+errors+" 筆");if(errors==0)success("預覽完成，可以匯入");else error("預覽中有錯誤，請修正 Excel 後重新選擇");}catch(Exception e){error("無法讀取 Excel："+e.getMessage());e.printStackTrace();}}
 @FXML private void onImportOpening(){if(openingFile==null){error("請先選擇 Excel 並預覽");return;}try{repository.importOpeningBalances(List.copyOf(openingTable.getItems()),currentUser,openingFile.getName());success("期初庫存匯入成功，共 "+openingTable.getItems().size()+" 筆");loadBalances();loadTransactions();importOpeningButton.setDisable(true);}catch(IllegalArgumentException|IllegalStateException e){error(e.getMessage());}catch(SQLException e){error("匯入失敗，所有資料已回復："+e.getMessage());e.printStackTrace();}}
 private void loadAll(){loadBalances();loadTransactions();loadWarehouses();}private void loadBalances(){try{List<InventoryBalance> v=repository.searchBalances(balanceSearchField.getText());balanceTable.getItems().setAll(v);balanceCountLabel.setText("共 "+v.size()+" 筆");}catch(SQLException e){error("無法讀取庫存；請先執行 inventory_schema.sql");e.printStackTrace();}}
 private void loadTransactions(){try{List<InventoryTransaction> v=repository.searchTransactions(transactionSearchField.getText());transactionTable.getItems().setAll(v);transactionCountLabel.setText("共 "+v.size()+" 筆");}catch(SQLException e){error("無法讀取庫存異動；請先執行 inventory_schema.sql");e.printStackTrace();}}
 private void loadWarehouses(){try{warehouseTable.getItems().setAll(repository.findWarehouses());}catch(SQLException e){error("無法讀取倉庫；請先執行 inventory_schema.sql");e.printStackTrace();}}
 private void success(String m){messageLabel.setStyle("-fx-text-fill:#15803d;");messageLabel.setText(m);}private void error(String m){messageLabel.setStyle("-fx-text-fill:#b91c1c;");messageLabel.setText(m);}
 @FXML private void onBackClick(){try{Parent root=new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/dashboard-view.fxml")).load();Scene scene=tabPane.getScene();scene.setRoot(root);((Stage)scene.getWindow()).setTitle("請採管理系統");}catch(IOException e){error("無法返回主畫面");e.printStackTrace();}}
}
