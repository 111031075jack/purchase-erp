module com.company.erp.purchaseerp {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires mysql.connector.j;
    requires static lombok;
    requires spring.security.crypto;
    requires org.apache.commons.logging;
    requires org.apache.poi.ooxml;

    opens com.company.erp.purchaseerp to javafx.fxml;
    exports com.company.erp.purchaseerp;
    exports com.company.erp.purchaseerp.controller;
    opens com.company.erp.purchaseerp.controller to javafx.fxml;
}
