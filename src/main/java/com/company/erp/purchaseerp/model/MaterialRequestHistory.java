package com.company.erp.purchaseerp.model;
import lombok.Value;import java.time.LocalDateTime;
@Value public class MaterialRequestHistory {String actionByDisplayName;String actionCode;String fromStatus;String toStatus;String comment;LocalDateTime actionAt;}
