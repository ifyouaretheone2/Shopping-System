package com.shop.controller;

import com.shop.model.CartItem;
import com.shop.model.Order;
import com.shop.model.Product;
import com.shop.service.ShopService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ShopController {
    private final ShopService shopService;

    public ShopController(ShopService shopService) {
        this.shopService = shopService;
    }

    @GetMapping("/products")
    public List<Product> products() {
        return shopService.getProducts();
    }

    @GetMapping("/cart")
    public List<CartItem> cart() {
        return shopService.getCart();
    }

    @PostMapping("/cart")
    public ResponseEntity<?> addToCart(@RequestBody Map<String, Object> payload) {
        try {
            Long productId = Long.valueOf(String.valueOf(payload.get("productId")));
            int quantity = Integer.parseInt(String.valueOf(payload.get("quantity")));
            shopService.addToCart(productId, quantity);
            return ResponseEntity.ok(Map.of("message", "已加入购物车"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/cart/{productId}")
    public ResponseEntity<?> removeFromCart(@PathVariable Long productId) {
        shopService.removeFromCart(productId);
        return ResponseEntity.ok(Map.of("message", "已删除"));
    }

    @DeleteMapping("/cart")
    public ResponseEntity<?> clearCart() {
        shopService.clearCart();
        return ResponseEntity.ok(Map.of("message", "购物车已清空"));
    }

    @PostMapping("/inventory/validate")
    public ResponseEntity<?> validateInventory() {
        try {
            Map<String, Object> result = shopService.validateCartStock();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/inventory/lock")
    public ResponseEntity<?> lockInventory() {
        try {
            String lockId = shopService.lockCartInventory();
            Map<String, Object> result = new HashMap<>();
            result.put("lockId", lockId);
            result.put("message", "库存已锁定");
            result.put("expiryMinutes", 10);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/checkout/with-lock")
    public ResponseEntity<?> checkoutWithLock(@RequestBody Map<String, String> payload) {
        try {
            String lockId = payload.get("lockId");
            String customerName = payload.get("customerName");
            String address = payload.get("address");
            
            Order order = shopService.checkoutWithLock(lockId, customerName, address);
            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/checkout")
    public ResponseEntity<?> checkout(@RequestBody Map<String, String> payload) {
        try {
            Order order = shopService.checkout(payload.get("customerName"), payload.get("address"));
            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/orders/{orderId}/rollback")
    public ResponseEntity<?> rollbackOrder(@PathVariable Long orderId) {
        try {
            boolean success = shopService.rollbackOrder(orderId);
            if (success) {
                return ResponseEntity.ok(Map.of("message", "订单已回滚，库存已恢复", "orderId", orderId));
            } else {
                return ResponseEntity.badRequest().body(Map.of("error", "回滚失败"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/products/{productId}/stock")
    public ResponseEntity<?> getProductStock(@PathVariable Long productId) {
        try {
            Map<String, Object> status = shopService.getProductStockStatus(productId);
            if (status.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(status);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/orders")
    public List<Order> orders() {
        return shopService.getOrders();
    }
}
