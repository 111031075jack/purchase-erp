package com.company.erp.purchaseerp.model;
import lombok.Value;import java.time.LocalDateTime;
@Value public class MaterialRequest {long id;String requestNo;String requesterDisplayName;String departmentName;String warehouseName;String purpose;MaterialRequestStatus status;LocalDateTime createdAt;LocalDateTime updatedAt;long requesterId;}
