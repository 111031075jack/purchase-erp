package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.*;
import com.company.erp.purchaseerp.repository.MaterialRequestRepository;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MaterialIssueListController {
    @FXML private Label pageTitleLabel, resultLabel, messageLabel;
    @FXML private TextField searchField;
    @FXML private TableView<MaterialRequest> requestTable;
    @FXML private TableColumn<MaterialRequest,String> noColumn,requesterColumn,departmentColumn,warehouseColumn,purposeColumn,statusColumn,createdColumn;
    @FXML private TableColumn<MaterialRequest,Void> actionColumn;
    private final MaterialRequestRepository repository=new MaterialRequestRepository();
    private User currentUser;
    private MaterialIssueListMode mode=MaterialIssueListMode.PENDING;

    @FXML private void initialize(){
        currentUser=UserSession.requireCurrentUser();
        if(!currentUser.isAdmin()&&!currentUser.hasRole("WAREHOUSE"))throw new IllegalStateException("你沒有發料作業權限");
        configureTable();load();
    }
    public void configure(MaterialIssueListMode value){mode=value;pageTitleLabel.setText(value.getTitle());requestTable.refresh();load();}
    private void configureTable(){
        noColumn.setCellValueFactory(d->text(d.getValue().getRequestNo()));requesterColumn.setCellValueFactory(d->text(d.getValue().getRequesterDisplayName()));departmentColumn.setCellValueFactory(d->text(d.getValue().getDepartmentName()));warehouseColumn.setCellValueFactory(d->text(d.getValue().getWarehouseName()));purposeColumn.setCellValueFactory(d->text(d.getValue().getPurpose()));statusColumn.setCellValueFactory(d->text(d.getValue().getStatus().getDisplayName()));DateTimeFormatter f=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");createdColumn.setCellValueFactory(d->text(f.format(d.getValue().getCreatedAt())));
        actionColumn.setCellFactory(c->new TableCell<>(){private final Button detail=new Button("查看明細"),start=new Button("開始發料"),reject=new Button("退回申請人"),process=new Button("填寫實發數量");private final HBox box=new HBox(7);{detail.setOnAction(e->showDetail(row()));start.setOnAction(e->start(row()));reject.setOnAction(e->reject(row()));process.setOnAction(e->process(row()));start.getStyleClass().add("primary-button");reject.getStyleClass().add("danger-button");process.getStyleClass().add("primary-button");}private MaterialRequest row(){return getTableView().getItems().get(getIndex());}@Override protected void updateItem(Void v,boolean empty){super.updateItem(v,empty);if(empty||getIndex()>=getTableView().getItems().size()){setGraphic(null);return;}box.getChildren().setAll(detail);if(mode==MaterialIssueListMode.PENDING)box.getChildren().addAll(start,reject);else if(mode==MaterialIssueListMode.ISSUING)box.getChildren().add(process);setGraphic(box);}});
    }
    @FXML private void onSearch(){load();}@FXML private void onClear(){searchField.clear();load();}
    private void load(){try{List<MaterialRequest> rows=repository.search(searchField.getText(),mode.getStatus(),null);requestTable.getItems().setAll(rows);resultLabel.setText("共 "+rows.size()+" 筆");}catch(SQLException e){error("無法讀取發料單");e.printStackTrace();}}
    private void start(MaterialRequest r){if(!confirm("確定開始處理 "+r.getRequestNo()+"？"))return;try{repository.startIssuing(r.getId(),currentUser);success("已轉為發料處理中");load();}catch(Exception e){error(e.getMessage());load();}}
    private void reject(MaterialRequest r){TextInputDialog d=new TextInputDialog();d.setTitle("退回領料申請");d.setHeaderText("退回 "+r.getRequestNo());d.setContentText("退回原因（必填）：");d.showAndWait().ifPresent(reason->{try{repository.reject(r.getId(),currentUser,reason);success("已退回申請人修改");load();}catch(Exception e){error(e.getMessage());}});}
    private void process(MaterialRequest r){try{FXMLLoader l=loader("material-issue-process-view.fxml");Parent root=l.load();((MaterialIssueProcessController)l.getController()).show(r.getId());replace(root,"發料處理－"+r.getRequestNo());}catch(IOException e){error("無法開啟發料處理畫面");e.printStackTrace();}}
    private void showDetail(MaterialRequest r){try{FXMLLoader l=loader("material-request-detail-view.fxml");Parent root=l.load();((MaterialRequestDetailController)l.getController()).show(r.getId());replace(root,"領料單明細");}catch(IOException e){error("無法開啟領料單明細");}}
    private boolean confirm(String text){Alert a=new Alert(Alert.AlertType.CONFIRMATION,text,ButtonType.OK,ButtonType.CANCEL);a.setHeaderText(null);return a.showAndWait().filter(ButtonType.OK::equals).isPresent();}
    private ReadOnlyStringWrapper text(String v){return new ReadOnlyStringWrapper(v==null?"":v);}
    private FXMLLoader loader(String name){return new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/"+name));}
    private void replace(Parent root,String title){Scene scene=requestTable.getScene();scene.setRoot(root);((Stage)scene.getWindow()).setTitle("請採管理系統－"+title);}
    @FXML private void onBack(){try{replace(loader("dashboard-view.fxml").load(),"主畫面");}catch(IOException e){error("無法返回主畫面");}}
    private void success(String text){messageLabel.setStyle("-fx-text-fill:#15803d;");messageLabel.setText(text);}private void error(String text){messageLabel.setStyle("-fx-text-fill:#b91c1c;");messageLabel.setText(text);}
}
