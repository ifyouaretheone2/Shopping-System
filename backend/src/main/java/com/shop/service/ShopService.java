package com.shop.service;

import com.shop.model.CartItem;
import com.shop.model.InventoryLock;
import com.shop.model.Order;
import com.shop.model.OrderItem;
import com.shop.model.Product;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ShopService {
    private final Map<Long, Product> products = new HashMap<>();
    private final Map<Long, Integer> cart = new HashMap<>();
    private final List<Order> orders = new ArrayList<>();
    private final AtomicLong orderId = new AtomicLong(1);

    private final InventoryService inventoryService;

    @Autowired
    public ShopService(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
        products.put(1L, new Product(1L, "机械键盘", "87键，红轴，RGB背光", 199.0, 30));
        products.put(2L, new Product(2L, "无线鼠标", "2.4G连接，静音按键", 89.0, 50));
        products.put(3L, new Product(3L, "USB-C 扩展坞", "7合1，支持4K输出", 159.0, 20));
    }

    public synchronized List<Product> getProducts() {
        return products.values().stream().sorted(Comparator.comparing(Product::getId)).toList();
    }

    public synchronized List<CartItem> getCart() {
        List<CartItem> result = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = products.get(entry.getKey());
            if (product != null) {
                result.add(new CartItem(product, entry.getValue()));
            }
        }
        return result;
    }

    public synchronized void addToCart(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("数量必须大于 0");
        }
        Product product = products.get(productId);
        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        int current = cart.getOrDefault(productId, 0);
        int next = current + quantity;
        
        if (!inventoryService.validateStock(productId, next, products)) {
            throw new IllegalArgumentException("库存不足或已被锁定");
        }
        
        cart.put(productId, next);
    }

    public synchronized void removeFromCart(Long productId) {
        cart.remove(productId);
    }

    public synchronized void clearCart() {
        cart.clear();
    }

    public Map<String, Object> validateCartStock() {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> itemsStatus = new ArrayList<>();
        boolean allValid = true;

        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Long productId = entry.getKey();
            int quantity = entry.getValue();
            Map<String, Object> itemStatus = inventoryService.getStockStatus(productId, products);
            itemStatus.put("requestedQuantity", quantity);
            itemStatus.put("isAvailable", inventoryService.validateStock(productId, quantity, products));
            
            if (!inventoryService.validateStock(productId, quantity, products)) {
                allValid = false;
            }
            itemsStatus.add(itemStatus);
        }

        result.put("allValid", allValid);
        result.put("itemsStatus", itemsStatus);
        result.put("validationTime", LocalDateTime.now());
        return result;
    }

    public String lockCartInventory() {
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("购物车为空");
        }
        return inventoryService.lockInventory(new HashMap<>(cart), products);
    }

    @Transactional(rollbackFor = Exception.class)
    public Order checkoutWithLock(String lockId, String customerName, String address) {
        if (customerName == null || customerName.isBlank() || address == null || address.isBlank()) {
            inventoryService.releaseLock(lockId);
            throw new IllegalArgumentException("收货信息不能为空");
        }

        InventoryLock lock = inventoryService.getLockById(lockId);
        if (lock == null || !"LOCKED".equals(lock.getStatus())) {
            throw new IllegalArgumentException("库存锁定已过期或无效，请重新下单");
        }

        Map<Long, Integer> lockedItems = lock.getLockedItems();
        if (lockedItems == null || lockedItems.isEmpty()) {
            inventoryService.releaseLock(lockId);
            throw new IllegalArgumentException("锁定的商品为空");
        }

        Long newOrderId = orderId.getAndIncrement();
        
        if (!inventoryService.confirmLock(lockId, newOrderId)) {
            throw new IllegalArgumentException("无法确认库存锁定");
        }

        try {
            List<OrderItem> items = new ArrayList<>();
            double total = 0.0;
            
            for (Map.Entry<Long, Integer> entry : lockedItems.entrySet()) {
                Long productId = entry.getKey();
                int quantity = entry.getValue();
                Product product = products.get(productId);
                
                if (product == null) {
                    throw new IllegalArgumentException("商品不存在: " + productId);
                }
                
                items.add(new OrderItem(product.getId(), product.getName(), quantity, product.getPrice()));
                total += product.getPrice() * quantity;
            }

            if (!inventoryService.deductStock(lockId, products)) {
                throw new RuntimeException("库存扣减失败");
            }

            Order order = new Order(newOrderId, customerName, address, items, total, LocalDateTime.now());
            order.setStatus("CONFIRMED");
            orders.add(order);
            
            for (Long productId : lockedItems.keySet()) {
                cart.remove(productId);
            }

            return order;

        } catch (Exception e) {
            inventoryService.rollbackStock(newOrderId, products);
            throw e;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Order checkout(String customerName, String address) {
        String lockId = null;
        try {
            lockId = lockCartInventory();
            return checkoutWithLock(lockId, customerName, address);
        } catch (Exception e) {
            if (lockId != null) {
                inventoryService.releaseLock(lockId);
            }
            throw e;
        }
    }

    public boolean rollbackOrder(Long orderId) {
        Order order = null;
        for (Order o : orders) {
            if (orderId.equals(o.getId())) {
                order = o;
                break;
            }
        }

        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        if ("ROLLED_BACK".equals(order.getStatus())) {
            throw new IllegalArgumentException("订单已回滚");
        }

        boolean result = inventoryService.rollbackStock(orderId, products);
        if (result) {
            order.setStatus("ROLLED_BACK");
        }
        return result;
    }

    public Map<String, Object> getProductStockStatus(Long productId) {
        return inventoryService.getStockStatus(productId, products);
    }

    public synchronized List<Order> getOrders() {
        return orders;
    }
}
