package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.*;
import com.company.erp.purchaseerp.repository.PurchaseRequestRepository;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.*;import javafx.scene.*;import javafx.scene.control.*;import javafx.scene.layout.HBox;import javafx.stage.Stage;
import java.io.IOException;import java.sql.SQLException;import java.time.format.DateTimeFormatter;import java.util.List;

public class PurchaseReceiptListController {
 @FXML private Label resultLabel,messageLabel;@FXML private TextField searchField;@FXML private TableView<PurchaseRequest> table;
 @FXML private TableColumn<PurchaseRequest,String> noColumn,requesterColumn,departmentColumn,purposeColumn,statusColumn,updatedColumn;@FXML private TableColumn<PurchaseRequest,Void> actionColumn;
 private final PurchaseRequestRepository repository=new PurchaseRequestRepository();private User user;
 @FXML private void initialize(){user=UserSession.requireCurrentUser();if(!user.isAdmin()&&!user.hasRole("WAREHOUSE"))throw new IllegalStateException("你沒有驗收入庫權限");configure();load();}
 private void configure(){noColumn.setCellValueFactory(d->text(d.getValue().getRequestNo()));requesterColumn.setCellValueFactory(d->text(d.getValue().getRequesterDisplayName()));departmentColumn.setCellValueFactory(d->text(d.getValue().getDepartmentName()));purposeColumn.setCellValueFactory(d->text(d.getValue().getPurpose()));statusColumn.setCellValueFactory(d->text(d.getValue().getStatus().getDisplayName()));updatedColumn.setCellValueFactory(d->text(d.getValue().getUpdatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))));actionColumn.setCellFactory(c->new TableCell<>(){private final Button detail=new Button("查看明細"),receive=new Button("填寫驗收資料");private final HBox box=new HBox(7);{box.getChildren().addAll(detail,receive);detail.setOnAction(e->detail(row()));receive.setOnAction(e->receive(row()));receive.getStyleClass().add("primary-button");}private PurchaseRequest row(){return getTableView().getItems().get(getIndex());}@Override protected void updateItem(Void v,boolean empty){super.updateItem(v,empty);setGraphic(empty||getIndex()>=getTableView().getItems().size()?null:box);}});}
 @FXML private void onSearch(){load();}@FXML private void onClear(){searchField.clear();load();}private void load(){try{List<PurchaseRequest> rows=repository.searchForUser(user,searchField.getText(),PurchaseRequestStatus.RECEIVING);table.getItems().setAll(rows);resultLabel.setText("共 "+rows.size()+" 筆");}catch(SQLException e){error("無法讀取待驗收單據");e.printStackTrace();}}
 private void receive(PurchaseRequest r){try{FXMLLoader l=loader("purchase-receipt-process-view.fxml");Parent root=l.load();((PurchaseReceiptProcessController)l.getController()).show(r);replace(root,"驗收入庫－"+r.getRequestNo());}catch(IOException e){error("無法開啟驗收入庫畫面");e.printStackTrace();}}
 private void detail(PurchaseRequest r){try{FXMLLoader l=loader("purchase-request-detail-view.fxml");Parent root=l.load();((PurchaseRequestDetailController)l.getController()).showRequest(r);replace(root,"請購單明細");}catch(IOException e){error("無法開啟明細");}}
 @FXML private void onBack(){try{replace(loader("dashboard-view.fxml").load(),"主畫面");}catch(IOException e){error("無法返回主畫面");}}
 private FXMLLoader loader(String f){return new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/"+f));}private void replace(Parent root,String title){Scene scene=table.getScene();scene.setRoot(root);((Stage)scene.getWindow()).setTitle("請採管理系統－"+title);}private ReadOnlyStringWrapper text(String s){return new ReadOnlyStringWrapper(s==null?"":s);}private void error(String s){messageLabel.setStyle("-fx-text-fill:#b91c1c;");messageLabel.setText(s);}
}
