package com.shop.service;

import com.shop.model.InventoryLock;
import com.shop.model.InventoryOperation;
import com.shop.model.Product;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class InventoryService {
    private final Map<String, InventoryLock> inventoryLocks = new HashMap<>();
    private final List<InventoryOperation> inventoryOperations = new ArrayList<>();
    private final AtomicLong operationId = new AtomicLong(1);

    private static final int LOCK_EXPIRY_MINUTES = 10;

    public boolean validateStock(Long productId, int quantity, Map<Long, Product> products) {
        Product product = products.get(productId);
        if (product == null) {
            return false;
        }
        int lockedQuantity = getLockedQuantity(productId);
        return product.getStock() - lockedQuantity >= quantity;
    }

    public boolean validateAllStock(Map<Long, Integer> items, Map<Long, Product> products) {
        for (Map.Entry<Long, Integer> entry : items.entrySet()) {
            if (!validateStock(entry.getKey(), entry.getValue(), products)) {
                return false;
            }
        }
        return true;
    }

    public int getLockedQuantity(Long productId) {
        int locked = 0;
        LocalDateTime now = LocalDateTime.now();
        for (InventoryLock lock : inventoryLocks.values()) {
            if ("LOCKED".equals(lock.getStatus()) && 
                lock.getExpiresAt().isAfter(now) &&
                lock.getLockedItems().containsKey(productId)) {
                locked += lock.getLockedItems().get(productId);
            }
        }
        return locked;
    }

    public synchronized String lockInventory(Map<Long, Integer> items, Map<Long, Product> products) 
            throws IllegalArgumentException {
        if (!validateAllStock(items, products)) {
            throw new IllegalArgumentException("库存不足，无法锁定库存");
        }

        String lockId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMinutes(LOCK_EXPIRY_MINUTES);

        InventoryLock lock = new InventoryLock(
            lockId,
            null,
            new HashMap<>(items),
            now,
            expiresAt,
            "LOCKED"
        );

        inventoryLocks.put(lockId, lock);
        return lockId;
    }

    public synchronized boolean confirmLock(String lockId, Long orderId) {
        InventoryLock lock = inventoryLocks.get(lockId);
        if (lock == null || !"LOCKED".equals(lock.getStatus())) {
            return false;
        }
        lock.setOrderId(orderId);
        lock.setStatus("CONFIRMED");
        return true;
    }

    public synchronized void releaseLock(String lockId) {
        InventoryLock lock = inventoryLocks.get(lockId);
        if (lock != null && "LOCKED".equals(lock.getStatus())) {
            lock.setStatus("RELEASED");
        }
    }

    public synchronized boolean deductStock(String lockId, Map<Long, Product> products) 
            throws IllegalArgumentException {
        InventoryLock lock = inventoryLocks.get(lockId);
        if (lock == null || !"CONFIRMED".equals(lock.getStatus())) {
            throw new IllegalArgumentException("无效的库存锁定");
        }

        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<Long, Integer> entry : lock.getLockedItems().entrySet()) {
            Long productId = entry.getKey();
            int quantity = entry.getValue();
            Product product = products.get(productId);

            if (product == null || product.getStock() < quantity) {
                throw new IllegalArgumentException("商品库存不足，无法扣减");
            }

            product.setStock(product.getStock() - quantity);

            InventoryOperation operation = new InventoryOperation(
                operationId.getAndIncrement(),
                productId,
                quantity,
                "DEDUCT",
                lock.getOrderId(),
                now,
                "COMPLETED"
            );
            inventoryOperations.add(operation);
        }

        lock.setStatus("DEDUCTED");
        return true;
    }

    public synchronized boolean rollbackStock(Long orderId, Map<Long, Product> products) {
        List<InventoryOperation> operations = getOperationsByOrderId(orderId);
        if (operations.isEmpty()) {
            return false;
        }

        boolean allRolledBack = true;
        LocalDateTime now = LocalDateTime.now();

        for (InventoryOperation operation : operations) {
            if (!"COMPLETED".equals(operation.getStatus()) || 
                !"DEDUCT".equals(operation.getOperationType())) {
                continue;
            }

            Product product = products.get(operation.getProductId());
            if (product != null) {
                product.setStock(product.getStock() + operation.getQuantity());
                operation.setStatus("ROLLED_BACK");

                InventoryOperation rollbackOp = new InventoryOperation(
                    operationId.getAndIncrement(),
                    operation.getProductId(),
                    operation.getQuantity(),
                    "ROLLBACK",
                    orderId,
                    now,
                    "COMPLETED"
                );
                inventoryOperations.add(rollbackOp);
            } else {
                allRolledBack = false;
            }
        }

        for (InventoryLock lock : inventoryLocks.values()) {
            if (orderId.equals(lock.getOrderId()) && "DEDUCTED".equals(lock.getStatus())) {
                lock.setStatus("ROLLED_BACK");
            }
        }

        return allRolledBack;
    }

    public List<InventoryOperation> getOperationsByOrderId(Long orderId) {
        List<InventoryOperation> result = new ArrayList<>();
        for (InventoryOperation op : inventoryOperations) {
            if (orderId.equals(op.getOrderId())) {
                result.add(op);
            }
        }
        return result;
    }

    public InventoryLock getLockById(String lockId) {
        return inventoryLocks.get(lockId);
    }

    public void cleanupExpiredLocks() {
        LocalDateTime now = LocalDateTime.now();
        List<String> expiredLocks = new ArrayList<>();
        
        for (Map.Entry<String, InventoryLock> entry : inventoryLocks.entrySet()) {
            InventoryLock lock = entry.getValue();
            if ("LOCKED".equals(lock.getStatus()) && lock.getExpiresAt().isBefore(now)) {
                expiredLocks.add(entry.getKey());
            }
        }

        for (String lockId : expiredLocks) {
            releaseLock(lockId);
        }
    }

    public Map<String, Object> getStockStatus(Long productId, Map<Long, Product> products) {
        Map<String, Object> status = new HashMap<>();
        Product product = products.get(productId);
        
        if (product != null) {
            int totalStock = product.getStock();
            int lockedStock = getLockedQuantity(productId);
            int availableStock = totalStock - lockedStock;
            
            status.put("productId", productId);
            status.put("productName", product.getName());
            status.put("totalStock", totalStock);
            status.put("lockedStock", lockedStock);
            status.put("availableStock", availableStock);
        }
        
        return status;
    }
}
