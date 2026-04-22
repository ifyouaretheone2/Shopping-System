package com.shop;

import com.shop.model.Order;
import com.shop.model.OrderItem;
import com.shop.model.Product;
import com.shop.service.InventoryService;
import com.shop.service.ShopService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class InventoryLockSnapshotTest {

    @Autowired
    private ShopService shopService;

    @Autowired
    private InventoryService inventoryService;

    private Product productKeyboard;
    private Product productMouse;

    @BeforeEach
    void setUp() {
        List<Product> products = shopService.getProducts();
        productKeyboard = products.stream().filter(p -> p.getId() == 1L).findFirst().orElse(null);
        productMouse = products.stream().filter(p -> p.getId() == 2L).findFirst().orElse(null);
        
        shopService.clearCart();
    }

    @Test
    void testLockSnapshotConsistency() {
        assertNotNull(productKeyboard, "机械键盘商品应存在");
        assertNotNull(productMouse, "无线鼠标商品应存在");
        
        int initialKeyboardStock = productKeyboard.getStock();
        int initialMouseStock = productMouse.getStock();
        
        shopService.addToCart(1L, 2);
        
        String lockId = shopService.lockCartInventory();
        assertNotNull(lockId, "锁定ID不应为空");
        
        shopService.addToCart(2L, 3);
        
        Order order = shopService.checkoutWithLock(lockId, "测试用户", "测试地址");
        
        assertNotNull(order, "订单不应为空");
        assertEquals("CONFIRMED", order.getStatus(), "订单状态应为已确认");
        
        List<OrderItem> items = order.getItems();
        assertEquals(1, items.size(), "订单应只包含锁定时的商品");
        
        OrderItem keyboardItem = items.stream()
                .filter(item -> item.getProductId() == 1L)
                .findFirst()
                .orElse(null);
        
        assertNotNull(keyboardItem, "订单应包含机械键盘");
        assertEquals(2, keyboardItem.getQuantity(), "机械键盘数量应为2");
        
        OrderItem mouseItem = items.stream()
                .filter(item -> item.getProductId() == 2L)
                .findFirst()
                .orElse(null);
        
        assertNull(mouseItem, "订单不应包含锁定后添加的无线鼠标");
        
        assertEquals(initialKeyboardStock - 2, productKeyboard.getStock(), 
                "机械键盘库存应扣减2");
        assertEquals(initialMouseStock, productMouse.getStock(), 
                "无线鼠标库存应保持不变");
        
        List<Product> currentProducts = shopService.getProducts();
        Product currentMouse = currentProducts.stream()
                .filter(p -> p.getId() == 2L)
                .findFirst()
                .orElse(null);
        assertNotNull(currentMouse, "无线鼠标商品应存在");
        
        boolean mouseInCart = shopService.getCart().stream()
                .anyMatch(item -> item.getProduct().getId() == 2L);
        assertTrue(mouseInCart, "锁定后添加的无线鼠标应仍在购物车中");
    }

    @Test
    void testInsufficientStock() {
        assertNotNull(productKeyboard, "机械键盘商品应存在");
        
        int initialStock = productKeyboard.getStock();
        int initialOrderCount = shopService.getOrders().size();
        
        int excessiveQuantity = initialStock + 10;
        
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            shopService.addToCart(1L, excessiveQuantity);
        });
        
        assertTrue(exception.getMessage().contains("库存不足") || 
                   exception.getMessage().contains("已被锁定"), 
                   "应抛出库存不足异常");
        
        assertEquals(initialStock, productKeyboard.getStock(), 
                "库存应保持不变");
        
        assertEquals(initialOrderCount, shopService.getOrders().size(), 
                "订单数量应保持不变");
        
        assertTrue(shopService.getCart().isEmpty(), 
                "购物车应保持为空");
    }

    @Test
    void testInsufficientStockAtLockTime() {
        assertNotNull(productKeyboard, "机械键盘商品应存在");
        
        int initialStock = productKeyboard.getStock();
        int initialOrderCount = shopService.getOrders().size();
        
        shopService.addToCart(1L, 1);
        
        int excessiveQuantity = initialStock + 10;
        
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            shopService.addToCart(1L, excessiveQuantity);
        });
        
        assertTrue(exception.getMessage().contains("库存不足") || 
                   exception.getMessage().contains("已被锁定"), 
                   "应抛出库存不足异常");
        
        assertEquals(initialStock, productKeyboard.getStock(), 
                "库存应保持不变");
        
        assertEquals(initialOrderCount, shopService.getOrders().size(), 
                "订单数量应保持不变");
    }
}
