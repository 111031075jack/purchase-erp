package com.company.erp.purchaseerp.model;
import lombok.Value;import java.time.LocalDateTime;
@Value public class MaterialRequestDetail {long id;String requestNo;String requesterUsername;String requesterDisplayName;String departmentCode;String departmentName;String warehouseCode;String warehouseName;String purpose;String remark;MaterialRequestStatus status;LocalDateTime submittedAt;LocalDateTime completedAt;LocalDateTime createdAt;}
