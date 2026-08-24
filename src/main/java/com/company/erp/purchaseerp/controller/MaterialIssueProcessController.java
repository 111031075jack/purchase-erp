package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.*;
import com.company.erp.purchaseerp.repository.MaterialRequestRepository;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.*;
import javafx.fxml.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

public class MaterialIssueProcessController {
    @FXML private Label noLabel,requesterLabel,departmentLabel,warehouseLabel,purposeLabel,messageLabel;
    @FXML private TableView<MaterialIssueItem> itemTable;
    @FXML private TableColumn<MaterialIssueItem,Number> lineColumn;
    @FXML private TableColumn<MaterialIssueItem,String> codeColumn,nameColumn,specColumn,requestedColumn,stockColumn,issueColumn,unitColumn;
    private final MaterialRequestRepository repository=new MaterialRequestRepository();
    private long requestId;

    @FXML private void initialize(){
        lineColumn.setCellValueFactory(d->new ReadOnlyObjectWrapper<>(d.getValue().getLineNo()));codeColumn.setCellValueFactory(d->text(d.getValue().getItemCode()));nameColumn.setCellValueFactory(d->text(d.getValue().getItemName()));specColumn.setCellValueFactory(d->text(d.getValue().getSpecification()));requestedColumn.setCellValueFactory(d->text(num(d.getValue().getRequestedQuantity())));stockColumn.setCellValueFactory(d->text(num(d.getValue().getCurrentStock())));unitColumn.setCellValueFactory(d->text(d.getValue().getUnit()));
        issueColumn.setCellFactory(c->new TableCell<>(){private final TextField field=new TextField();{field.setPrefWidth(115);field.focusedProperty().addListener((o,old,focused)->{if(!focused)save();});field.setOnAction(e->save());}private void save(){if(getIndex()<0||getIndex()>=getTableView().getItems().size())return;String value=field.getText().trim();try{getTableView().getItems().get(getIndex()).setIssueQuantity(value.isEmpty()?null:new BigDecimal(value));field.setStyle("");}catch(NumberFormatException e){getTableView().getItems().get(getIndex()).setIssueQuantity(null);field.setStyle("-fx-border-color:#dc2626;");}}@Override protected void updateItem(String value,boolean empty){super.updateItem(value,empty);if(empty||getIndex()>=getTableView().getItems().size()){setGraphic(null);return;}field.setText(num(getTableView().getItems().get(getIndex()).getIssueQuantity()));setGraphic(field);}});
    }
    public void show(long id){requestId=id;try{MaterialRequestDetail d=repository.findDetail(id);if(d.getStatus()!=MaterialRequestStatus.ISSUING)throw new IllegalStateException("此領料單不在發料處理中");noLabel.setText(d.getRequestNo());requesterLabel.setText(d.getRequesterDisplayName());departmentLabel.setText(d.getDepartmentName());warehouseLabel.setText(d.getWarehouseCode()+" - "+d.getWarehouseName());purposeLabel.setText(d.getPurpose());itemTable.getItems().setAll(repository.findIssueItems(id));}catch(Exception e){error(e.getMessage());}}
    @FXML private void onComplete(){itemTable.requestFocus();Alert a=new Alert(Alert.AlertType.CONFIRMATION,"完成後會立即扣除庫存，且不能重複發料。確定繼續？",ButtonType.OK,ButtonType.CANCEL);a.setHeaderText("確認完成發料");if(a.showAndWait().filter(ButtonType.OK::equals).isEmpty())return;try{repository.completeIssue(requestId,UserSession.requireCurrentUser(),itemTable.getItems());success("發料完成，庫存與異動紀錄已更新");new Alert(Alert.AlertType.INFORMATION,"發料完成，庫存已扣除。",ButtonType.OK).showAndWait();backToIssuing();}catch(IllegalArgumentException|IllegalStateException e){error(e.getMessage());}catch(SQLException e){error("發料失敗，資料已全部回復："+e.getMessage());e.printStackTrace();}}
    @FXML private void onBack(){backToIssuing();}
    private void backToIssuing(){try{FXMLLoader l=new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/material-issue-list-view.fxml"));Parent root=l.load();((MaterialIssueListController)l.getController()).configure(MaterialIssueListMode.ISSUING);Scene scene=itemTable.getScene();scene.setRoot(root);((Stage)scene.getWindow()).setTitle("請採管理系統－發料處理中");}catch(IOException e){error("無法返回發料清單");}}
    private ReadOnlyStringWrapper text(String v){return new ReadOnlyStringWrapper(v==null?"":v);}private String num(BigDecimal v){return v==null?"":v.stripTrailingZeros().toPlainString();}private void success(String t){messageLabel.setStyle("-fx-text-fill:#15803d;");messageLabel.setText(t);}private void error(String t){messageLabel.setStyle("-fx-text-fill:#b91c1c;");messageLabel.setText(t);}
}
