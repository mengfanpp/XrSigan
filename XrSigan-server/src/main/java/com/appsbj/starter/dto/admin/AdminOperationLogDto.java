package com.appsbj.starter.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;

public class AdminOperationLogDto {

    private UUID id;
    private UUID userId;
    private String operatorName;
    private String operation;
    private String resourceType;
    private String resourceTypeLabel;
    private UUID resourceId;
    private String ipAddress;
    private String details;
    private String userAgent;
    private LocalDateTime createdAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public String getResourceTypeLabel() { return resourceTypeLabel; }
    public void setResourceTypeLabel(String resourceTypeLabel) { this.resourceTypeLabel = resourceTypeLabel; }
    public UUID getResourceId() { return resourceId; }
    public void setResourceId(UUID resourceId) { this.resourceId = resourceId; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
