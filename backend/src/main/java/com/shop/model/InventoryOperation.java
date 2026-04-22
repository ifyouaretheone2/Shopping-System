package com.shop.model;

import java.time.LocalDateTime;

public class InventoryOperation {
    private Long operationId;
    private Long productId;
    private int quantity;
    private String operationType;
    private Long orderId;
    private LocalDateTime operationTime;
    private String status;

    public InventoryOperation() {
    }

    public InventoryOperation(Long operationId, Long productId, int quantity, String operationType,
                              Long orderId, LocalDateTime operationTime, String status) {
        this.operationId = operationId;
        this.productId = productId;
        this.quantity = quantity;
        this.operationType = operationType;
        this.orderId = orderId;
        this.operationTime = operationTime;
        this.status = status;
    }

    public Long getOperationId() {
        return operationId;
    }

    public void setOperationId(Long operationId) {
        this.operationId = operationId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getOperationType() {
        return operationType;
    }

    public void setOperationType(String operationType) {
        this.operationType = operationType;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public LocalDateTime getOperationTime() {
        return operationTime;
    }

    public void setOperationTime(LocalDateTime operationTime) {
        this.operationTime = operationTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
