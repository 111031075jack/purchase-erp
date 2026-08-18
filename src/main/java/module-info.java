module com.company.erp.purchaseerp {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.company.erp.purchaseerp to javafx.fxml;
    exports com.company.erp.purchaseerp;
}