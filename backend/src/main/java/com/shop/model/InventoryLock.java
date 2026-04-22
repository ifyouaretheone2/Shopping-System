package com.shop.model;

import java.time.LocalDateTime;
import java.util.Map;

public class InventoryLock {
    private String lockId;
    private Long orderId;
    private Map<Long, Integer> lockedItems;
    private LocalDateTime lockedAt;
    private LocalDateTime expiresAt;
    private String status;

    public InventoryLock() {
    }

    public InventoryLock(String lockId, Long orderId, Map<Long, Integer> lockedItems, 
                         LocalDateTime lockedAt, LocalDateTime expiresAt, String status) {
        this.lockId = lockId;
        this.orderId = orderId;
        this.lockedItems = lockedItems;
        this.lockedAt = lockedAt;
        this.expiresAt = expiresAt;
        this.status = status;
    }

    public String getLockId() {
        return lockId;
    }

    public void setLockId(String lockId) {
        this.lockId = lockId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Map<Long, Integer> getLockedItems() {
        return lockedItems;
    }

    public void setLockedItems(Map<Long, Integer> lockedItems) {
        this.lockedItems = lockedItems;
    }

    public LocalDateTime getLockedAt() {
        return lockedAt;
    }

    public void setLockedAt(LocalDateTime lockedAt) {
        this.lockedAt = lockedAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
