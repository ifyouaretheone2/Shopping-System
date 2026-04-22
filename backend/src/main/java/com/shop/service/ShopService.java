package com.shop.service;

import com.shop.model.CartItem;
import com.shop.model.Order;
import com.shop.model.OrderItem;
import com.shop.model.Product;
import org.springframework.stereotype.Service;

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

    public ShopService() {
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
        if (next > product.getStock()) {
            throw new IllegalArgumentException("库存不足");
        }
        cart.put(productId, next);
    }

    public synchronized void removeFromCart(Long productId) {
        cart.remove(productId);
    }

    public synchronized void clearCart() {
        cart.clear();
    }

    public synchronized Order checkout(String customerName, String address) {
        if (customerName == null || customerName.isBlank() || address == null || address.isBlank()) {
            throw new IllegalArgumentException("收货信息不能为空");
        }
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("购物车为空");
        }

        List<OrderItem> items = new ArrayList<>();
        double total = 0.0;
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = products.get(entry.getKey());
            int quantity = entry.getValue();
            if (product == null || quantity > product.getStock()) {
                throw new IllegalArgumentException("商品库存不足，无法下单");
            }
            product.setStock(product.getStock() - quantity);
            items.add(new OrderItem(product.getId(), product.getName(), quantity, product.getPrice()));
            total += product.getPrice() * quantity;
        }

        Order order = new Order(orderId.getAndIncrement(), customerName, address, items, total, LocalDateTime.now());
        orders.add(order);
        cart.clear();
        return order;
    }

    public synchronized List<Order> getOrders() {
        return orders;
    }
}
